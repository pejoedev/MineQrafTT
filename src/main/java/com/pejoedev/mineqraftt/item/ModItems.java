package com.pejoedev.mineqraftt.item;

import com.pejoedev.mineqraftt.MineQrafTT;
import net.minecraft.core.Registry;
import net.minecraft.core.component.DataComponents;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceKey;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.Rarity;

import java.util.function.Function;

public final class ModItems {
	private ModItems() {}

	public static final PostalNoteItem POSTAL_NOTE = register("postal_note",
		p -> new PostalNoteItem(p, PostalNoteItem.Kind.POSTAL), new Item.Properties());
	public static final PostalNoteItem SEALED_NOTE = register("sealed_note",
		p -> new PostalNoteItem(p, PostalNoteItem.Kind.SEALED), new Item.Properties());
	public static final PostalNoteItem VOID_ADDRESS = register("void_address",
		p -> new PostalNoteItem(p, PostalNoteItem.Kind.VOID), new Item.Properties().rarity(Rarity.UNCOMMON));
	public static final RealityShardItem REALITY_SHARD = register("reality_shard", RealityShardItem::new, new Item.Properties().rarity(Rarity.EPIC));
	public static final GuideBookItem GUIDE_BOOK = register("guide_book", GuideBookItem::new,
		new Item.Properties().stacksTo(1).component(DataComponents.WRITTEN_BOOK_CONTENT, GuideBookItem.content()));
	public static final SubtitleItem SUBTITLE = register("subtitle", SubtitleItem::new, new Item.Properties().stacksTo(16));

	private static <T extends Item> T register(String name, Function<Item.Properties, T> factory, Item.Properties properties) {
		ResourceKey<Item> key = ResourceKey.create(Registries.ITEM, MineQrafTT.id(name));
		return Registry.register(BuiltInRegistries.ITEM, key, factory.apply(properties.setId(key)));
	}

	public static void init() {}
}
