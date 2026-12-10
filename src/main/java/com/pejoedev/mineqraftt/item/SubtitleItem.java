package com.pejoedev.mineqraftt.item;

import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.item.component.TooltipDisplay;

import java.util.function.Consumer;

public class SubtitleItem extends Item {
	public SubtitleItem(Properties properties) {
		super(properties);
	}

	@Override
	public void appendHoverText(ItemStack stack, TooltipContext context, TooltipDisplay display, Consumer<Component> builder, TooltipFlag flag) {
		SubtitleData data = stack.get(ModComponents.SUBTITLE);
		if (data == null) {
			builder.accept(Component.translatable("tooltip.mineqraftt.subtitle.blank").withStyle(ChatFormatting.GRAY));
			return;
		}
		builder.accept(Component.literal("\"" + data.message() + "\"").withStyle(ChatFormatting.WHITE));
		builder.accept(Component.translatable("tooltip.mineqraftt.subtitle.from", data.playerName(), data.worldName(), data.dimension())
			.withStyle(ChatFormatting.GRAY));
		if (flag.isAdvanced()) {
			builder.accept(Component.literal(data.playerUuid()).withStyle(ChatFormatting.DARK_GRAY));
		}
	}
}
