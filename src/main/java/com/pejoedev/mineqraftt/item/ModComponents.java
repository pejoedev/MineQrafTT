package com.pejoedev.mineqraftt.item;

import com.pejoedev.mineqraftt.MineQrafTT;
import net.minecraft.core.Registry;
import net.minecraft.core.component.DataComponentType;
import net.minecraft.core.registries.BuiltInRegistries;

public final class ModComponents {
	private ModComponents() {}

	public static final DataComponentType<PostalAddress> POSTAL_ADDRESS = Registry.register(BuiltInRegistries.DATA_COMPONENT_TYPE,
		MineQrafTT.id("postal_address"),
		DataComponentType.<PostalAddress>builder().persistent(PostalAddress.CODEC).networkSynchronized(PostalAddress.STREAM_CODEC).build());

	public static final DataComponentType<SubtitleData> SUBTITLE = Registry.register(BuiltInRegistries.DATA_COMPONENT_TYPE,
		MineQrafTT.id("subtitle"),
		DataComponentType.<SubtitleData>builder().persistent(SubtitleData.CODEC).networkSynchronized(SubtitleData.STREAM_CODEC).build());

	public static final DataComponentType<ShardData> REALITY_SHARD = Registry.register(BuiltInRegistries.DATA_COMPONENT_TYPE,
		MineQrafTT.id("reality_shard"),
		DataComponentType.<ShardData>builder().persistent(ShardData.CODEC).networkSynchronized(ShardData.STREAM_CODEC).build());

	public static void init() {}
}
