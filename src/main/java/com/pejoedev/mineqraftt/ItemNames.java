package com.pejoedev.mineqraftt;

import net.minecraft.core.component.DataComponents;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.world.item.ItemStack;

/** Turns an item into a topic or message string: its custom (anvil) name, or else its item id like "oak_planks". */
public final class ItemNames {
	private ItemNames() {}

	public static String of(ItemStack stack) {
		if (stack.isEmpty()) return "";
		if (stack.has(DataComponents.CUSTOM_NAME)) {
			return stack.getHoverName().getString();
		}
		return BuiltInRegistries.ITEM.getKey(stack.getItem()).getPath();
	}

	/** The full item id, e.g. "minecraft:oak_planks", or "" for an empty slot. */
	public static String fullId(ItemStack stack) {
		if (stack.isEmpty()) return "";
		return BuiltInRegistries.ITEM.getKey(stack.getItem()).toString();
	}
}
