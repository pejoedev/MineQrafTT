package com.pejoedev.mineqraftt.protocol;

import net.minecraft.core.component.DataComponents;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.world.item.ItemStack;

/** Text forms of an item, used when a message is plain text instead of item JSON. */
public final class ItemText {
	private ItemText() {}

	/** Whether {@code text} is the item's custom name, its id ("minecraft:oak_planks") or its short id ("oak_planks"). */
	public static boolean matches(ItemStack stack, String text) {
		String t = text.trim();
		if (stack.has(DataComponents.CUSTOM_NAME) && t.equals(stack.getHoverName().getString())) return true;
		var id = BuiltInRegistries.ITEM.getKey(stack.getItem());
		return t.equals(id.toString()) || t.equals(id.getPath());
	}
}
