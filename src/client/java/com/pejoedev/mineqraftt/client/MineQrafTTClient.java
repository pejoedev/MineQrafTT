package com.pejoedev.mineqraftt.client;

import com.pejoedev.mineqraftt.machine.Machine;
import com.pejoedev.mineqraftt.machine.MachineMenu;
import com.pejoedev.mineqraftt.machine.entity.BulletinBoardBlockEntity;
import net.fabricmc.api.ClientModInitializer;
import net.minecraft.client.core.registries.BuiltInClientRegistries;
import net.minecraft.client.core.registries.ClientRegistries;
import net.minecraft.client.gui.screens.MenuScreens;
import net.minecraft.client.renderer.blockentity.BlockEntityRendererProvider;
import net.minecraft.core.Registry;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceKey;
import net.minecraft.world.entity.player.Inventory;

public class MineQrafTTClient implements ClientModInitializer {
	@Override
	public void onInitializeClient() {
		GuidePageMemory.init();
		for (Machine machine : Machine.values()) {
			Registry.register(BuiltInClientRegistries.MENU_SCREEN,
				ResourceKey.create(ClientRegistries.MENU_SCREEN, BuiltInRegistries.MENU.getKey(machine.menuType())),
				new ScreenFactory(machine));
		}

		BlockEntityRendererProvider<BulletinBoardBlockEntity, BulletinBoardRenderer.State> board = BulletinBoardRenderer::new;
		Registry.register(BuiltInClientRegistries.BLOCK_ENTITY_RENDERER,
			ResourceKey.create(ClientRegistries.BLOCK_ENTITY_RENDERER, BuiltInRegistries.BLOCK_ENTITY_TYPE.getKey(Machine.BULLETIN_BOARD.blockEntityType())),
			board);
	}

	/**
	 * The screen registry rejects duplicate values, so every machine gets its own factory object
	 * (a plain {@code MachineScreen::new} would be one shared instance).
	 */
	private record ScreenFactory(Machine machine) implements MenuScreens.ScreenConstructor<MachineMenu, MachineScreen> {
		@Override
		public MachineScreen create(MachineMenu menu, Inventory inventory, Component title) {
			return new MachineScreen(menu, inventory, title);
		}
	}
}
