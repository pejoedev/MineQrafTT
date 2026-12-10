package com.pejoedev.mineqraftt.machine.entity;

import com.pejoedev.mineqraftt.machine.Duplication;
import com.pejoedev.mineqraftt.machine.Machine;
import com.pejoedev.mineqraftt.machine.MachineBlockEntity;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.state.BlockState;

/**
 * On a rising redstone edge, uses up one original and one matching blank, and puts two identical copies of the
 * original in the output. See {@link Duplication} for what can be copied.
 */
public class DuplicatorBlockEntity extends MachineBlockEntity {
	private static final int ORIGINAL = 0, BLANK = 1, OUTPUT = 2;

	public DuplicatorBlockEntity(BlockPos pos, BlockState state) {
		super(Machine.DUPLICATOR, pos, state);
	}

	@Override
	public void onRedstone(ServerLevel level, int power, boolean wasPowered) {
		if (!isRisingEdge(power, wasPowered)) return;
		ItemStack original = getItem(ORIGINAL);
		ItemStack blank = getItem(BLANK);
		if (!Duplication.fits(original, blank)) return;

		ItemStack copies = original.copyWithCount(2);
		ItemStack output = getItem(OUTPUT);
		if (output.isEmpty()) {
			setItem(OUTPUT, copies);
		} else if (ItemStack.isSameItemSameComponents(output, copies) && output.getCount() + 2 <= output.getMaxStackSize()) {
			output.grow(2);
		} else {
			return;
		}
		original.shrink(1);
		blank.shrink(1);
		setChanged();
	}
}
