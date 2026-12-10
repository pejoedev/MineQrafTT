package com.pejoedev.mineqraftt.machine;

import net.minecraft.world.Container;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.inventory.ContainerData;
import net.minecraft.world.inventory.Slot;
import net.minecraft.world.item.ItemStack;

/** One menu class for every machine; the slots come from the machine's layout. */
public class MachineMenu extends AbstractContainerMenu {
	private final Machine machine;
	private final Container container;
	private final ContainerData data;

	public MachineMenu(Machine machine, int containerId, Inventory inventory, Container container, ContainerData data) {
		super(machine.menuType(), containerId);
		MachineLayout layout = machine.layout();
		checkContainerSize(container, layout.size());
		this.machine = machine;
		this.container = container;
		this.data = data;
		container.startOpen(inventory.player);

		for (int i = 0; i < layout.size(); i++) {
			MachineLayout.SlotSpec spec = layout.slots().get(i);
			addSlot(new Slot(container, i, spec.x(), spec.y(), Slot.Section.CONTAINER) {
				@Override
				public boolean mayPlace(ItemStack stack) {
					return spec.kind().accepts(stack);
				}
			});
		}
		addStandardInventorySlots(inventory, 8, 84);
		addDataSlots(data);
	}

	public Machine machine() {
		return machine;
	}

	public int status() {
		return data.get(0);
	}

	public ItemStack containerItem(int slot) {
		return container.getItem(slot);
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
			int size = machine.layout().size();
			if (slotIndex < size) {
				if (!moveItemStackTo(stack, size, slots.size(), true)) return ItemStack.EMPTY;
			} else if (!moveItemStackTo(stack, 0, size, false)) { // only lands in slots whose mayPlace allows it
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
