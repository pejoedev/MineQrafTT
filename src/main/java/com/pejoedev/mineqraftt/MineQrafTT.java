package com.pejoedev.mineqraftt;

import com.pejoedev.mineqraftt.config.MqttConfig;
import com.pejoedev.mineqraftt.item.ModComponents;
import com.pejoedev.mineqraftt.item.ModItems;
import com.pejoedev.mineqraftt.machine.Machine;
import com.pejoedev.mineqraftt.mqtt.MqttManager;
import net.fabricmc.api.ModInitializer;
import net.fabricmc.fabric.api.command.v2.CommandRegistrationCallback;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerLifecycleEvents;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerTickEvents;
import net.fabricmc.fabric.api.message.v1.ServerMessageEvents;
import net.minecraft.resources.Identifier;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

public class MineQrafTT implements ModInitializer {
	public static final String MOD_ID = "mineqraftt";
	public static final Logger LOGGER = LoggerFactory.getLogger(MOD_ID);

	@Override
	public void onInitialize() {
		MqttConfig.load();
		ModComponents.init();
		ModItems.init();
		Machine.registerAll();
		ModCreativeTab.init();

		ServerLifecycleEvents.SERVER_STARTING.register(server -> MqttManager.start());
		ServerLifecycleEvents.SERVER_STOPPED.register(server -> {
			MqttCommand.clear();
			MqttManager.stop();
			ChatLog.clear();
		});
		ServerTickEvents.END_SERVER_TICK.register(server -> {
			MqttManager.tick();
			MqttCommand.tick(server);
		});
		CommandRegistrationCallback.EVENT.register((dispatcher, buildContext, selection) -> MqttCommand.register(dispatcher));
		ServerMessageEvents.CHAT_MESSAGE.register((message, sender, params) -> ChatLog.add(sender, message.signedContent()));
	}

	public static Identifier id(String path) {
		return Identifier.fromNamespaceAndPath(MOD_ID, path);
	}
}
