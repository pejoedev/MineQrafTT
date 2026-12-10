package com.pejoedev.mineqraftt;

import com.mojang.brigadier.CommandDispatcher;
import com.mojang.brigadier.arguments.StringArgumentType;
import com.mojang.brigadier.context.CommandContext;
import com.pejoedev.mineqraftt.config.MqttConfig;
import com.pejoedev.mineqraftt.mqtt.MqttListener;
import com.pejoedev.mineqraftt.mqtt.MqttManager;
import net.minecraft.ChatFormatting;
import net.minecraft.commands.CommandPermissionLevels;
import net.minecraft.commands.CommandSourceStack;
import net.minecraft.commands.Commands;
import net.minecraft.network.chat.Component;
import net.minecraft.server.MinecraftServer;

import java.util.ArrayList;
import java.util.List;

/**
 * /mqtt status                      connection, broker and subscriptions
 * /mqtt subscribe &lt;topic&gt;           show messages on a topic (wildcards allowed) for 10 seconds
 * /mqtt publish &lt;topic&gt; &lt;message&gt;   send a message
 * Topics get the configured prefix, like addresses on notes. Quote topics with '/', '#' or '+': "farm/#".
 */
public final class MqttCommand {
	private static final int LISTEN_TICKS = 200;
	private static final int MAX_SHOWN_LENGTH = 200;

	/** A temporary subscription that prints to whoever ran the command. Server thread only. */
	private record Listener(CommandSourceStack source, String topic, long expiresAt) implements MqttListener {
		@Override
		public void onMqttMessage(String topic, String payload) {
			String shown = payload.length() > MAX_SHOWN_LENGTH ? payload.substring(0, MAX_SHOWN_LENGTH) + "..." : payload;
			source.sendSuccess(() -> Component.empty()
				.append(Component.literal("[" + topic + "] ").withStyle(ChatFormatting.AQUA))
				.append(Component.literal(shown)), false);
		}
	}

	private static final List<Listener> LISTENERS = new ArrayList<>();

	private MqttCommand() {}

	public static void register(CommandDispatcher<CommandSourceStack> dispatcher) {
		dispatcher.register(Commands.literal("mqtt")
			.requires(Commands.hasPermission(CommandPermissionLevels.LEVEL_GAMEMASTERS))
			.then(Commands.literal("status").executes(MqttCommand::status))
			.then(Commands.literal("subscribe")
				.then(Commands.argument("topic", StringArgumentType.string()).executes(MqttCommand::subscribe)))
			.then(Commands.literal("publish")
				.then(Commands.argument("topic", StringArgumentType.string())
					.then(Commands.argument("message", StringArgumentType.greedyString()).executes(MqttCommand::publish)))));
	}

	private static int status(CommandContext<CommandSourceStack> context) {
		MqttConfig config = MqttConfig.get();
		boolean connected = MqttManager.isConnected();
		CommandSourceStack source = context.getSource();
		source.sendSuccess(() -> Component.translatable(connected ? "command.mineqraftt.status.connected" : "command.mineqraftt.status.disconnected")
			.withStyle(connected ? ChatFormatting.GREEN : ChatFormatting.RED), false);
		source.sendSuccess(() -> Component.translatable("command.mineqraftt.status.broker", config.brokerUrl), false);
		source.sendSuccess(() -> Component.translatable("command.mineqraftt.status.login",
			config.username.isEmpty() ? "-" : config.username), false);
		source.sendSuccess(() -> Component.translatable("command.mineqraftt.status.prefix",
			config.topicPrefix.isEmpty() ? "-" : config.topicPrefix), false);
		source.sendSuccess(() -> Component.translatable("command.mineqraftt.status.subscriptions", MqttManager.subscriptionCount()), false);
		return connected ? 1 : 0;
	}

	private static int subscribe(CommandContext<CommandSourceStack> context) {
		CommandSourceStack source = context.getSource();
		String topic = StringArgumentType.getString(context, "topic");
		if (topic.isBlank()) {
			source.sendFailure(Component.translatable("command.mineqraftt.empty_topic"));
			return 0;
		}
		if (!MqttManager.isConnected()) {
			source.sendFailure(Component.translatable("command.mineqraftt.not_connected"));
			return 0;
		}
		Listener listener = new Listener(source, topic, source.getServer().overworld().getGameTime() + LISTEN_TICKS);
		LISTENERS.add(listener);
		MqttManager.register(listener, topic);
		source.sendSuccess(() -> Component.translatable("command.mineqraftt.subscribed", MqttManager.applyPrefix(topic), LISTEN_TICKS / 20), false);
		return 1;
	}

	private static int publish(CommandContext<CommandSourceStack> context) {
		CommandSourceStack source = context.getSource();
		String topic = StringArgumentType.getString(context, "topic");
		String message = StringArgumentType.getString(context, "message");
		if (topic.isBlank() || topic.contains("#") || topic.contains("+")) {
			source.sendFailure(Component.translatable("command.mineqraftt.bad_publish_topic"));
			return 0;
		}
		if (!MqttManager.isConnected()) {
			source.sendFailure(Component.translatable("command.mineqraftt.not_connected"));
			return 0;
		}
		MqttManager.publish(topic, message);
		source.sendSuccess(() -> Component.translatable("command.mineqraftt.published", MqttManager.applyPrefix(topic)), false);
		return 1;
	}

	/** Ends subscriptions whose 10 seconds are up. Called every server tick. */
	public static void tick(MinecraftServer server) {
		if (LISTENERS.isEmpty()) return;
		long now = server.overworld().getGameTime();
		LISTENERS.removeIf(listener -> {
			if (now < listener.expiresAt()) return false;
			MqttManager.unregister(listener);
			listener.source().sendSuccess(() -> Component.translatable("command.mineqraftt.unsubscribed",
				MqttManager.applyPrefix(listener.topic())).withStyle(ChatFormatting.GRAY), false);
			return true;
		});
	}

	public static void clear() {
		LISTENERS.clear();
	}
}
