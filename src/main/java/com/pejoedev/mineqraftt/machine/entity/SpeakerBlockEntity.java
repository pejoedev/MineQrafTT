package com.pejoedev.mineqraftt.machine.entity;

import com.google.gson.JsonObject;
import com.pejoedev.mineqraftt.item.ModComponents;
import com.pejoedev.mineqraftt.item.SubtitleData;
import com.pejoedev.mineqraftt.machine.Machine;
import com.pejoedev.mineqraftt.machine.MachineBlockEntity;
import com.pejoedev.mineqraftt.protocol.Addresses;
import com.pejoedev.mineqraftt.protocol.Messages;
import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.core.BlockPos;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.state.BlockState;

/**
 * Says things in chat. On a rising redstone edge it uses up one Subtitle and says it. With an address, it also says
 * every {"chat": "...", "name": "..."} message that arrives there (at most {@link #MAX_CHATS_PER_SECOND} per second).
 */
public class SpeakerBlockEntity extends MachineBlockEntity {
	private static final int ADDRESS = 0, SUBTITLE = 1;
	private static final int MAX_CHATS_PER_SECOND = 5;
	private static final int MAX_LENGTH = 256;

	private int chatsThisSecond;
	private int tickCounter;

	public SpeakerBlockEntity(BlockPos pos, BlockState state) {
		super(Machine.SPEAKER, pos, state);
	}

	@Override
	public void serverTick(ServerLevel level) {
		keepSubscribed(Addresses.receiveFilter(getItem(ADDRESS)));
		if (++tickCounter >= 20) {
			tickCounter = 0;
			chatsThisSecond = 0;
		}
	}

	@Override
	public void onRedstone(ServerLevel level, int power, boolean wasPowered) {
		if (!isRisingEdge(power, wasPowered)) return;
		ItemStack stack = getItem(SUBTITLE);
		SubtitleData data = stack.get(ModComponents.SUBTITLE);
		if (data == null) return;

		say(level, data.playerName(), data.worldName() + ", " + data.dimension(), data.message());
		stack.shrink(1);
		setChanged();
	}

	@Override
	public void onMqttMessage(String topic, String payload) {
		if (isRemoved() || !(level instanceof ServerLevel serverLevel)) return;
		JsonObject message = Messages.parse(payload);
		if (message == null) return;
		String chat = Messages.string(message, Messages.CHAT);
		if (chat == null || chat.isBlank() || chatsThisSecond >= MAX_CHATS_PER_SECOND) return;
		chatsThisSecond++;

		String name = Messages.string(message, Messages.NAME);
		say(serverLevel, name == null || name.isBlank() ? "MQTT" : limit(name, 32), "MQTT " + topic, limit(chat, MAX_LENGTH));
	}

	private static void say(ServerLevel level, String name, String where, String text) {
		level.getServer().getPlayerList().broadcastSystemMessage(Component.translatable("chat.mineqraftt.speaker",
			Component.literal(name).withStyle(ChatFormatting.AQUA),
			Component.literal(where).withStyle(ChatFormatting.GRAY),
			Component.literal(text).withStyle(ChatFormatting.WHITE)
		).withStyle(ChatFormatting.GOLD), false);
	}

	private static String limit(String text, int max) {
		return text.length() <= max ? text : text.substring(0, max) + "...";
	}
}
