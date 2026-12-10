package com.pejoedev.mineqraftt.machine;

import com.pejoedev.mineqraftt.mqtt.MqttListener;
import com.pejoedev.mineqraftt.mqtt.MqttManager;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.NonNullList;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.ContainerHelper;
import net.minecraft.world.WorldlyContainer;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.inventory.ContainerData;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.entity.BaseContainerBlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.storage.ValueInput;
import net.minecraft.world.level.storage.ValueOutput;
import org.jspecify.annotations.Nullable;

import java.util.Objects;
import java.util.stream.IntStream;

/**
 * Inventory, hopper access, GUI and MQTT subscription handling shared by all machines.
 * Subclasses react to redstone ({@link #onRedstone}), ticks ({@link #serverTick}) and messages ({@link #onMqttMessage}).
 */
public abstract class MachineBlockEntity extends BaseContainerBlockEntity implements WorldlyContainer, MqttListener {
	protected final Machine machine;
	private NonNullList<ItemStack> items;
	/** Shown in the GUI; meaning depends on the machine. 0 = nothing to show. */
	protected int status;
	private @Nullable String subscribedFilter;

	private final ContainerData data = new ContainerData() {
		@Override
		public int get(int index) {
			return status;
		}

		@Override
		public void set(int index, int value) {
			status = value;
		}

		@Override
		public int getCount() {
			return 1;
		}
	};

	protected MachineBlockEntity(Machine machine, BlockPos pos, BlockState state) {
		super(machine.blockEntityType(), pos, state);
		this.machine = machine;
		this.items = NonNullList.withSize(machine.layout().size(), ItemStack.EMPTY);
	}

	// ------------------------------------------------------------ behaviour hooks

	/** Neighbouring redstone changed. {@code wasPowered} is the state before this change. */
	public void onRedstone(ServerLevel level, int power, boolean wasPowered) {}

	public void serverTick(ServerLevel level) {}

	/** Comparator output (0-15), for machines with {@link Machine#hasComparatorOutput()}. */
	public int comparatorSignal() {
		return 0;
	}

	/** Called by the block every server tick: keeps the connection light up to date, then {@link #serverTick}. */
	final void baseTick(ServerLevel level) {
		if (machine.networked()) {
			BlockState state = getBlockState();
			boolean online = MqttManager.isConnected();
			if (state.hasProperty(MachineBlock.ONLINE) && state.getValue(MachineBlock.ONLINE) != online) {
				level.setBlock(worldPosition, state.setValue(MachineBlock.ONLINE, online), Block.UPDATE_CLIENTS);
			}
		}
		serverTick(level);
	}

	@Override
	public void onMqttMessage(String topic, String payload) {}

	protected static boolean isRisingEdge(int power, boolean wasPowered) {
		return power > 0 && !wasPowered;
	}

	/** Subscribes to {@code filter} (without prefix), or unsubscribes when null. Cheap to call every tick. */
	protected void keepSubscribed(@Nullable String filter) {
		if (Objects.equals(filter, subscribedFilter)) return;
		if (filter == null) {
			MqttManager.unregister(this);
		} else {
			MqttManager.register(this, filter);
		}
		subscribedFilter = filter;
	}

	@Override
	public void setRemoved() {
		super.setRemoved();
		keepSubscribed(null);
	}

	/** Puts a stack into the OUTPUT slots; returns what did not fit. */
	protected ItemStack insertIntoOutputs(ItemStack stack) {
		for (int i = 0; i < getContainerSize() && !stack.isEmpty(); i++) {
			if (machine.layout().kind(i) != SlotKind.OUTPUT) continue;
			ItemStack existing = getItem(i);
			if (existing.isEmpty()) {
				setItem(i, stack);
				return ItemStack.EMPTY;
			}
			if (ItemStack.isSameItemSameComponents(existing, stack)) {
				int move = Math.min(stack.getCount(), existing.getMaxStackSize() - existing.getCount());
				existing.grow(move);
				stack.shrink(move);
			}
		}
		setChanged();
		return stack;
	}

	protected boolean hasEmptyOutput() {
		for (int i = 0; i < getContainerSize(); i++) {
			if (machine.layout().kind(i) == SlotKind.OUTPUT && getItem(i).isEmpty()) return true;
		}
		return false;
	}

	protected void setStatus(int status) {
		this.status = status;
		setChanged();
	}

	// ------------------------------------------------------------ container

	@Override
	public int getContainerSize() {
		return machine.layout().size();
	}

	@Override
	protected NonNullList<ItemStack> getItems() {
		return items;
	}

	@Override
	protected void setItems(NonNullList<ItemStack> items) {
		this.items = items;
	}

	@Override
	public boolean canPlaceItem(int slot, ItemStack stack) {
		return machine.layout().kind(slot).accepts(stack);
	}

	@Override
	public int[] getSlotsForFace(Direction direction) {
		return IntStream.range(0, getContainerSize()).toArray();
	}

	@Override
	public boolean canPlaceItemThroughFace(int slot, ItemStack stack, @Nullable Direction direction) {
		return machine.layout().kind(slot).acceptsFromHopper(stack);
	}

	@Override
	public boolean canTakeItemThroughFace(int slot, ItemStack stack, Direction direction) {
		return machine.layout().kind(slot) == SlotKind.OUTPUT;
	}

	@Override
	protected Component getDefaultName() {
		return Component.translatable(machine.block().getDescriptionId());
	}

	@Override
	protected AbstractContainerMenu createMenu(int containerId, Inventory inventory) {
		return new MachineMenu(machine, containerId, inventory, this, data);
	}

	@Override
	protected void loadAdditional(ValueInput input) {
		super.loadAdditional(input);
		items = NonNullList.withSize(getContainerSize(), ItemStack.EMPTY);
		ContainerHelper.loadAllItems(input, items);
	}

	@Override
	protected void saveAdditional(ValueOutput output) {
		super.saveAdditional(output);
		ContainerHelper.saveAllItems(output, items);
	}
}
