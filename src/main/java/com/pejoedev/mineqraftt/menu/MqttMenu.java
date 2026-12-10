package com.pejoedev.mineqraftt.menu;

import com.pejoedev.mineqraftt.block.ModBlocks;
import com.pejoedev.mineqraftt.block.MqttBlockEntity;
import net.minecraft.world.Container;
import net.minecraft.world.SimpleContainer;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.inventory.MenuType;
import net.minecraft.world.inventory.Slot;
import net.minecraft.world.item.ItemStack;

/** Menu for both blocks: a topic slot, a message slot and the player inventory. */
public class MqttMenu extends AbstractContainerMenu {
	public static final int SLOT_X = 8;
	public static final int TOPIC_SLOT_Y = 20;
	public static final int MESSAGE_SLOT_Y = 50;

	private final Container container;

	/** Client-side constructor. */
	public static MqttMenu transmitter(int containerId, Inventory inventory) {
		return new MqttMenu(ModBlocks.TRANSMITTER_MENU, containerId, inventory, new SimpleContainer(MqttBlockEntity.SIZE) {
			@Override
			public int getMaxStackSize() {
				return 1;
			}
		});
	}

	/** Client-side constructor. */
	public static MqttMenu receiver(int containerId, Inventory inventory) {
		return new MqttMenu(ModBlocks.RECEIVER_MENU, containerId, inventory, new SimpleContainer(MqttBlockEntity.SIZE) {
			@Override
			public int getMaxStackSize() {
				return 1;
			}
		});
	}

	public MqttMenu(MenuType<?> type, int containerId, Inventory inventory, Container container) {
		super(type, containerId);
		checkContainerSize(container, MqttBlockEntity.SIZE);
		this.container = container;
		container.startOpen(inventory.player);
		addSlot(new Slot(container, MqttBlockEntity.TOPIC_SLOT, SLOT_X, TOPIC_SLOT_Y, Slot.Section.CONTAINER));
		addSlot(new Slot(container, MqttBlockEntity.MESSAGE_SLOT, SLOT_X, MESSAGE_SLOT_Y, Slot.Section.CONTAINER));
		addStandardInventorySlots(inventory, 8, 84);
	}

	public boolean isReceiver() {
		return getType() == ModBlocks.RECEIVER_MENU;
	}

	public ItemStack getTopicStack() {
		return container.getItem(MqttBlockEntity.TOPIC_SLOT);
	}

	public ItemStack getMessageStack() {
		return container.getItem(MqttBlockEntity.MESSAGE_SLOT);
	}

	@Override
	public boolean stillValid(Player player) {
		return container.stillValid(player);
	}

	@Override
	public void removed(Player player) {
		super.removed(player);
		container.stopOpen(player);
	}

	@Override
	public ItemStack quickMoveStack(Player player, int slotIndex) {
		ItemStack result = ItemStack.EMPTY;
		Slot slot = slots.get(slotIndex);
		if (slot.hasItem()) {
			ItemStack stack = slot.getItem();
			result = stack.copy();
			int size = MqttBlockEntity.SIZE;
			if (slotIndex < size) {
				if (!moveItemStackTo(stack, size, slots.size(), true)) return ItemStack.EMPTY;
			} else if (!moveItemStackTo(stack, 0, size, false)) {
				return ItemStack.EMPTY;
			}

			if (stack.isEmpty()) {
				slot.setByPlayer(ItemStack.EMPTY);
			} else {
				slot.setChanged();
			}
			if (stack.getCount() == result.getCount()) return ItemStack.EMPTY;
			slot.onTake(player, stack);
		}
		return result;
	}
}
