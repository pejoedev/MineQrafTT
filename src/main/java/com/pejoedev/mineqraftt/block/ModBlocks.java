package com.pejoedev.mineqraftt.block;

import com.pejoedev.mineqraftt.MineQrafTT;
import com.pejoedev.mineqraftt.menu.MqttMenu;
import net.fabricmc.fabric.api.creativetab.v1.CreativeModeTabEvents;
import net.minecraft.core.Registry;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceKey;
import net.minecraft.world.flag.FeatureFlags;
import net.minecraft.world.inventory.MenuType;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.CreativeModeTabs;
import net.minecraft.world.item.Item;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.sounds.BlockSoundSets;
import net.minecraft.world.level.block.state.BlockBehaviour;
import net.minecraft.world.level.material.MapColor;

import java.util.Set;
import java.util.function.Function;

public final class ModBlocks {
	private ModBlocks() {}

	public static final Block TRANSMITTER = registerBlock("mqtt_transmitter", MqttTransmitterBlock::new);
	public static final Block RECEIVER = registerBlock("mqtt_receiver", MqttReceiverBlock::new);

	public static final BlockEntityType<MqttTransmitterBlockEntity> TRANSMITTER_BLOCK_ENTITY = Registry.register(
		BuiltInRegistries.BLOCK_ENTITY_TYPE, MineQrafTT.id("mqtt_transmitter"),
		new BlockEntityType<>(MqttTransmitterBlockEntity::new, Set.of(TRANSMITTER))
	);
	public static final BlockEntityType<MqttReceiverBlockEntity> RECEIVER_BLOCK_ENTITY = Registry.register(
		BuiltInRegistries.BLOCK_ENTITY_TYPE, MineQrafTT.id("mqtt_receiver"),
		new BlockEntityType<>(MqttReceiverBlockEntity::new, Set.of(RECEIVER))
	);

	public static final MenuType<MqttMenu> TRANSMITTER_MENU = Registry.register(
		BuiltInRegistries.MENU, MineQrafTT.id("mqtt_transmitter"), new MenuType<>(MqttMenu::transmitter, FeatureFlags.VANILLA_SET)
	);
	public static final MenuType<MqttMenu> RECEIVER_MENU = Registry.register(
		BuiltInRegistries.MENU, MineQrafTT.id("mqtt_receiver"), new MenuType<>(MqttMenu::receiver, FeatureFlags.VANILLA_SET)
	);

	private static Block registerBlock(String name, Function<BlockBehaviour.Properties, Block> factory) {
		ResourceKey<Block> blockKey = ResourceKey.create(Registries.BLOCK, MineQrafTT.id(name));
		Block block = factory.apply(BlockBehaviour.Properties.of()
			.mapColor(MapColor.METAL)
			.strength(3.5F)
			.sound(BlockSoundSets.METAL)
			.requiresCorrectToolForDrops()
			.setId(blockKey));
		Registry.register(BuiltInRegistries.BLOCK, blockKey, block);

		ResourceKey<Item> itemKey = ResourceKey.create(Registries.ITEM, MineQrafTT.id(name));
		Registry.register(BuiltInRegistries.ITEM, itemKey, new BlockItem(block, new Item.Properties().useBlockDescriptionPrefix().setId(itemKey)));
		return block;
	}

	public static void init() {
		CreativeModeTabEvents.modifyOutputEvent(CreativeModeTabs.REDSTONE_BLOCKS).register(output -> {
			output.accept(TRANSMITTER);
			output.accept(RECEIVER);
		});
	}
}
