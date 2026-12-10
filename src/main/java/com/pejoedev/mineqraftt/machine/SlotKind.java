package com.pejoedev.mineqraftt.machine;

import com.pejoedev.mineqraftt.item.ModComponents;
import com.pejoedev.mineqraftt.item.ModItems;
import com.pejoedev.mineqraftt.protocol.Addresses;
import net.minecraft.tags.ItemTags;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;

import java.util.function.Predicate;

/**
 * What a machine slot accepts. OUTPUT slots accept nothing from players or hoppers, but hoppers may pull from them.
 * ITEM slots (message and filter) take any item from players, but not from hoppers, so hoppers can't fill them by accident.
 */
public enum SlotKind {
	POSTAL_NOTE(Addresses::isPostalNote),
	ANY_NOTE(Addresses::isNote),
	NAME_TAG(stack -> stack.is(Items.NAME_TAG)),
	PACKAGE(stack -> stack.is(ItemTags.SHULKER_BOXES) || stack.is(ItemTags.BUNDLES) || stack.is(ModItems.SUBTITLE)),
	/** Paper or a blank (unrecorded) Subtitle. */
	PAPER(stack -> stack.is(Items.PAPER) || (stack.is(ModItems.SUBTITLE) && !stack.has(ModComponents.SUBTITLE))),
	SUBTITLE(stack -> stack.is(ModItems.SUBTITLE)),
	ITEM(stack -> true, false),
	PLAIN_PAPER(stack -> stack.is(Items.PAPER)),
	/** What a Fax Machine can send: written books, books and quills, recorded Subtitles. */
	DOCUMENT(Documents::isDocument),
	BOOK(stack -> stack.is(Items.BOOK)),
	INK_SAC(stack -> stack.is(Items.INK_SAC)),
	FEATHER(stack -> stack.is(Items.FEATHER)),
	WRITABLE_BOOK(stack -> stack.is(Items.WRITABLE_BOOK)),
	DUPLICATE_ORIGINAL(Duplication::isOriginal),
	DUPLICATE_BLANK(Duplication::isBlank),
	OUTPUT(stack -> false);

	private final Predicate<ItemStack> filter;
	private final boolean hopperInsert;

	SlotKind(Predicate<ItemStack> filter) {
		this(filter, true);
	}

	SlotKind(Predicate<ItemStack> filter, boolean hopperInsert) {
		this.filter = filter;
		this.hopperInsert = hopperInsert;
	}

	public boolean accepts(ItemStack stack) {
		return filter.test(stack);
	}

	public boolean acceptsFromHopper(ItemStack stack) {
		return hopperInsert && accepts(stack);
	}
}
