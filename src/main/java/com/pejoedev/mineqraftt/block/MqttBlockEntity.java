package com.pejoedev.mineqraftt.block;

import com.pejoedev.mineqraftt.ItemNames;
import com.pejoedev.mineqraftt.menu.MqttMenu;
import net.minecraft.core.BlockPos;
import net.minecraft.core.NonNullList;
import net.minecraft.world.ContainerHelper;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.entity.BaseContainerBlockEntity;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.storage.ValueInput;
import net.minecraft.world.level.storage.ValueOutput;

/** Shared base: a two-slot inventory whose items name the topic (slot 0) and the message (slot 1). */
public abstract class MqttBlockEntity extends BaseContainerBlockEntity {
	public static final int TOPIC_SLOT = 0;
	public static final int MESSAGE_SLOT = 1;
	public static final int SIZE = 2;

	private NonNullList<ItemStack> items = NonNullList.withSize(SIZE, ItemStack.EMPTY);

	protected MqttBlockEntity(BlockEntityType<?> type, BlockPos pos, BlockState state) {
		super(type, pos, state);
	}

	public String getTopic() {
		return ItemNames.of(items.get(TOPIC_SLOT));
	}

	public String getMessage() {
		return ItemNames.of(items.get(MESSAGE_SLOT));
	}

	protected abstract boolean isReceiver();

	@Override
	public int getContainerSize() {
		return SIZE;
	}

	@Override
	public int getMaxStackSize() {
		return 1; // one item per slot is enough to name something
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
	protected AbstractContainerMenu createMenu(int containerId, Inventory inventory) {
		return new MqttMenu(isReceiver() ? ModBlocks.RECEIVER_MENU : ModBlocks.TRANSMITTER_MENU, containerId, inventory, this);
	}

	@Override
	protected void loadAdditional(ValueInput input) {
		super.loadAdditional(input);
		items = NonNullList.withSize(SIZE, ItemStack.EMPTY);
		ContainerHelper.loadAllItems(input, items);
	}

	@Override
	protected void saveAdditional(ValueOutput output) {
		super.saveAdditional(output);
		ContainerHelper.saveAllItems(output, items);
	}
}
