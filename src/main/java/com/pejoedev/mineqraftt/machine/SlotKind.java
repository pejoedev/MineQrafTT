package com.pejoedev.mineqraftt.machine;

import com.pejoedev.mineqraftt.item.ModItems;
import com.pejoedev.mineqraftt.protocol.Addresses;
import net.minecraft.tags.ItemTags;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;

import java.util.function.Predicate;

/** What a machine slot accepts. OUTPUT slots accept nothing from players or hoppers, but hoppers may pull from them. */
public enum SlotKind {
	POSTAL_NOTE(Addresses::isPostalNote),
	ANY_NOTE(Addresses::isNote),
	NAME_TAG(stack -> stack.is(Items.NAME_TAG)),
	PACKAGE(stack -> stack.is(ItemTags.SHULKER_BOXES) || stack.is(ItemTags.BUNDLES) || stack.is(ModItems.SUBTITLE)),
	PAPER(stack -> stack.is(Items.PAPER)),
	SUBTITLE(stack -> stack.is(ModItems.SUBTITLE)),
	OUTPUT(stack -> false);

	private final Predicate<ItemStack> filter;

	SlotKind(Predicate<ItemStack> filter) {
		this.filter = filter;
	}

	public boolean accepts(ItemStack stack) {
		return filter.test(stack);
	}
}
