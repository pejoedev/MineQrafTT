package com.pejoedev.mineqraftt.item;

import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.item.component.TooltipDisplay;

import java.util.function.Consumer;

/** Postal Note (send + receive, no wildcards) and Void Address (receive only, wildcards allowed). */
public class PostalNoteItem extends Item {
	private final boolean voidAddress;

	public PostalNoteItem(Properties properties, boolean voidAddress) {
		super(properties);
		this.voidAddress = voidAddress;
	}

	public boolean isVoidAddress() {
		return voidAddress;
	}

	@Override
	public void appendHoverText(ItemStack stack, TooltipContext context, TooltipDisplay display, Consumer<Component> builder, TooltipFlag flag) {
		PostalAddress address = stack.get(ModComponents.POSTAL_ADDRESS);
		if (address == null) {
			if (voidAddress) {
				builder.accept(Component.translatable("tooltip.mineqraftt.address", "#").withStyle(ChatFormatting.GRAY));
			}
			builder.accept(Component.translatable("tooltip.mineqraftt.unsigned").withStyle(ChatFormatting.RED));
			return;
		}
		builder.accept(Component.translatable("tooltip.mineqraftt.address", address.address()).withStyle(ChatFormatting.GRAY));
		builder.accept(Component.translatable("tooltip.mineqraftt.sender", address.senderName()).withStyle(ChatFormatting.DARK_GRAY));
		if (voidAddress) {
			builder.accept(Component.translatable("tooltip.mineqraftt.receive_only").withStyle(ChatFormatting.DARK_PURPLE));
		}
	}
}
