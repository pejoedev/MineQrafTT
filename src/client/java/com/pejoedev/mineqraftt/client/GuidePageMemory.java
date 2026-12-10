package com.pejoedev.mineqraftt.client;

import com.pejoedev.mineqraftt.MineQrafTT;
import com.pejoedev.mineqraftt.client.mixin.BookViewScreenAccessor;
import com.pejoedev.mineqraftt.item.ModItems;
import net.fabricmc.fabric.api.client.screen.v1.ScreenEvents;
import net.fabricmc.loader.api.FabricLoader;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.gui.screens.inventory.BookViewScreen;

import java.io.IOException;
import java.lang.ref.WeakReference;
import java.nio.file.Files;
import java.nio.file.Path;

/** Opens the guide on the page it was closed on, also after a restart (config/mineqraftt-guide-page.txt). */
public final class GuidePageMemory {
	private static final Path FILE = FabricLoader.getInstance().getConfigDir().resolve(MineQrafTT.MOD_ID + "-guide-page.txt");

	private static int page = -1;
	/** The guide screen already set to the remembered page; init also runs again on resize, which must not reset it. */
	private static WeakReference<Screen> handled = new WeakReference<>(null);

	private GuidePageMemory() {}

	public static void init() {
		ScreenEvents.AFTER_INIT.register((client, screen, width, height) -> {
			// Exactly BookViewScreen: lecterns use a subclass and keep their own page.
			if (screen.getClass() != BookViewScreen.class || handled.get() == screen || !holdingGuide(client)) return;
			handled = new WeakReference<>(screen);
			((BookViewScreen) screen).setPage(load());
			ScreenEvents.remove(screen).register(closed -> save(((BookViewScreenAccessor) closed).mineqraftt$getCurrentPage()));
		});
	}

	private static boolean holdingGuide(Minecraft client) {
		return client.player != null
			&& (client.player.getMainHandItem().is(ModItems.GUIDE_BOOK) || client.player.getOffhandItem().is(ModItems.GUIDE_BOOK));
	}

	private static int load() {
		if (page < 0) {
			try {
				page = Integer.parseInt(Files.readString(FILE).trim());
			} catch (IOException | NumberFormatException e) {
				page = 0;
			}
		}
		return page;
	}

	private static void save(int newPage) {
		if (newPage == page) return;
		page = newPage;
		try {
			Files.writeString(FILE, Integer.toString(page));
		} catch (IOException e) {
			MineQrafTT.LOGGER.warn("Could not save the guide page: {}", e.getMessage());
		}
	}
}
