package com.pejoedev.mineqraftt.client;

import com.pejoedev.mineqraftt.block.ModBlocks;
import com.pejoedev.mineqraftt.menu.MqttMenu;
import net.fabricmc.api.ClientModInitializer;
import net.minecraft.client.core.registries.BuiltInClientRegistries;
import net.minecraft.client.core.registries.ClientRegistries;
import net.minecraft.client.gui.screens.MenuScreens;
import net.minecraft.core.Registry;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.ResourceKey;
import net.minecraft.world.inventory.MenuType;

public class MineQrafTTClient implements ClientModInitializer {
	@Override
	public void onInitializeClient() {
		registerScreen(ModBlocks.TRANSMITTER_MENU);
		registerScreen(ModBlocks.RECEIVER_MENU);
	}

	private static void registerScreen(MenuType<MqttMenu> type) {
		MenuScreens.ScreenConstructor<MqttMenu, MqttScreen> factory = MqttScreen::new;
		Registry.register(BuiltInClientRegistries.MENU_SCREEN,
			ResourceKey.create(ClientRegistries.MENU_SCREEN, BuiltInRegistries.MENU.getKey(type)), factory);
	}
}
