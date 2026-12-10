package com.pejoedev.mineqraftt.item;

import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.item.component.TooltipDisplay;

import java.util.function.Consumer;

/** Stands in for a received item from a mod that is not installed here. */
public class RealityShardItem extends Item {
	public RealityShardItem(Properties properties) {
		super(properties);
	}

	@Override
	public void appendHoverText(ItemStack stack, TooltipContext context, TooltipDisplay display, Consumer<Component> builder, TooltipFlag flag) {
		ShardData data = stack.get(ModComponents.REALITY_SHARD);
		if (data == null) return;
		builder.accept(Component.literal(data.itemId()).withStyle(ChatFormatting.LIGHT_PURPLE));
		builder.accept(Component.translatable("tooltip.mineqraftt.reality_shard").withStyle(ChatFormatting.DARK_GRAY));
	}
}
