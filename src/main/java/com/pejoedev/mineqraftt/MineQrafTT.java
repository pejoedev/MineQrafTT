package com.pejoedev.mineqraftt;

import com.pejoedev.mineqraftt.block.ModBlocks;
import com.pejoedev.mineqraftt.config.MqttConfig;
import com.pejoedev.mineqraftt.mqtt.MqttManager;
import net.fabricmc.api.ModInitializer;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerLifecycleEvents;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerTickEvents;
import net.minecraft.resources.Identifier;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

public class MineQrafTT implements ModInitializer {
	public static final String MOD_ID = "mineqraftt";
	public static final Logger LOGGER = LoggerFactory.getLogger(MOD_ID);

	@Override
	public void onInitialize() {
		MqttConfig.load();
		ModBlocks.init();

		ServerLifecycleEvents.SERVER_STARTING.register(server -> MqttManager.start());
		ServerLifecycleEvents.SERVER_STOPPED.register(server -> MqttManager.stop());
		ServerTickEvents.END_SERVER_TICK.register(server -> MqttManager.tick());
	}

	public static Identifier id(String path) {
		return Identifier.fromNamespaceAndPath(MOD_ID, path);
	}
}
