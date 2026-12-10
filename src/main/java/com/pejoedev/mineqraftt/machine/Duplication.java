package com.pejoedev.mineqraftt.machine;

import com.pejoedev.mineqraftt.item.ModComponents;
import com.pejoedev.mineqraftt.item.ModItems;
import com.pejoedev.mineqraftt.protocol.Addresses;
import net.minecraft.core.component.DataComponents;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;

/**
 * What the Duplicator can copy, and onto what:
 * a Subtitle onto Paper, a renamed Name Tag onto a plain Name Tag, a signed note onto an unsigned note of the same kind.
 */
public final class Duplication {
	private Duplication() {}

	public static boolean isOriginal(ItemStack stack) {
		if (stack.is(ModItems.SUBTITLE)) return stack.has(ModComponents.SUBTITLE);
		if (stack.is(Items.NAME_TAG)) return stack.has(DataComponents.CUSTOM_NAME);
		if (Addresses.isNote(stack)) return stack.has(ModComponents.POSTAL_ADDRESS);
		return false;
	}

	public static boolean isBlank(ItemStack stack) {
		if (stack.is(Items.PAPER)) return true;
		if (stack.is(Items.NAME_TAG)) return !stack.has(DataComponents.CUSTOM_NAME);
		if (Addresses.isNote(stack)) return !stack.has(ModComponents.POSTAL_ADDRESS);
		return false;
	}

	/** Whether {@code blank} is the right blank for {@code original}. */
	public static boolean fits(ItemStack original, ItemStack blank) {
		if (!isOriginal(original) || !isBlank(blank)) return false;
		if (original.is(ModItems.SUBTITLE)) return blank.is(Items.PAPER);
		return blank.is(original.getItem()); // name tag onto name tag, Postal Note onto Postal Note, ...
	}
}
