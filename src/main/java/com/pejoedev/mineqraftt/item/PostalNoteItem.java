package com.pejoedev.mineqraftt.item;

import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.item.component.TooltipDisplay;

import java.util.function.Consumer;

/** Postal Note, Sealed Postal Note and Void Address: all carry an address once a Signer signs them. */
public class PostalNoteItem extends Item {
	public enum Kind {
		/** Send and receive; no wildcards. */
		POSTAL,
		/** Like POSTAL, but a PO Box with it only accepts packages from the player who signed it. */
		SEALED,
		/** Receive only; wildcards allowed. */
		VOID
	}

	private final Kind kind;

	public PostalNoteItem(Properties properties, Kind kind) {
		super(properties);
		this.kind = kind;
	}

	public Kind kind() {
		return kind;
	}

	@Override
	public void appendHoverText(ItemStack stack, TooltipContext context, TooltipDisplay display, Consumer<Component> builder, TooltipFlag flag) {
		PostalAddress address = stack.get(ModComponents.POSTAL_ADDRESS);
		if (address == null) {
			if (kind == Kind.VOID) {
				builder.accept(Component.translatable("tooltip.mineqraftt.address", "#").withStyle(ChatFormatting.GRAY));
			}
			builder.accept(Component.translatable("tooltip.mineqraftt.unsigned").withStyle(ChatFormatting.RED));
		} else {
			builder.accept(Component.translatable("tooltip.mineqraftt.address", address.address()).withStyle(ChatFormatting.GRAY));
			builder.accept(Component.translatable("tooltip.mineqraftt.sender", address.senderName()).withStyle(ChatFormatting.DARK_GRAY));
		}
		switch (kind) {
			case VOID -> builder.accept(Component.translatable("tooltip.mineqraftt.receive_only").withStyle(ChatFormatting.DARK_PURPLE));
			case SEALED -> builder.accept(Component.translatable("tooltip.mineqraftt.sealed").withStyle(ChatFormatting.GOLD));
			case POSTAL -> {}
		}
	}
}
