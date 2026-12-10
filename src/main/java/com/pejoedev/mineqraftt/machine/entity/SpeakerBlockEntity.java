package com.pejoedev.mineqraftt.machine.entity;

import com.pejoedev.mineqraftt.item.ModComponents;
import com.pejoedev.mineqraftt.item.SubtitleData;
import com.pejoedev.mineqraftt.machine.Machine;
import com.pejoedev.mineqraftt.machine.MachineBlockEntity;
import net.minecraft.ChatFormatting;
import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.state.BlockState;

/** On a rising redstone edge, uses up one Subtitle and says it in chat. */
public class SpeakerBlockEntity extends MachineBlockEntity {
	public SpeakerBlockEntity(BlockPos pos, BlockState state) {
		super(Machine.SPEAKER, pos, state);
	}

	@Override
	public void onRedstone(ServerLevel level, int power, boolean wasPowered) {
		if (!isRisingEdge(power, wasPowered)) return;
		ItemStack stack = getItem(0);
		SubtitleData data = stack.get(ModComponents.SUBTITLE);
		if (data == null) return;

		level.getServer().getPlayerList().broadcastSystemMessage(Component.translatable("chat.mineqraftt.speaker",
			Component.literal(data.playerName()).withStyle(ChatFormatting.AQUA),
			Component.literal(data.worldName() + ", " + data.dimension()).withStyle(ChatFormatting.GRAY),
			Component.literal(data.message()).withStyle(ChatFormatting.WHITE)
		).withStyle(ChatFormatting.GOLD), false);
		stack.shrink(1);
		setChanged();
	}
}
