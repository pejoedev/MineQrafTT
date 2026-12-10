package com.pejoedev.mineqraftt.protocol;

import com.pejoedev.mineqraftt.item.ModComponents;
import com.pejoedev.mineqraftt.item.ModItems;
import com.pejoedev.mineqraftt.item.PostalAddress;
import com.pejoedev.mineqraftt.item.PostalNoteItem;
import net.minecraft.world.item.ItemStack;
import org.jspecify.annotations.Nullable;

/** Reads MQTT addresses from Postal Notes and Void Addresses. Topics returned here do not include the config prefix. */
public final class Addresses {
	/** Void Addresses without a signature listen to everything. */
	public static final String VOID_DEFAULT = "#";

	private Addresses() {}

	/** Postal Notes and Sealed Postal Notes: the notes that can send. */
	public static boolean isPostalNote(ItemStack stack) {
		return stack.is(ModItems.POSTAL_NOTE) || stack.is(ModItems.SEALED_NOTE);
	}

	public static boolean isSealed(ItemStack stack) {
		return stack.is(ModItems.SEALED_NOTE);
	}

	public static boolean isNote(ItemStack stack) {
		return stack.getItem() instanceof PostalNoteItem;
	}

	/** Topic to send to: only signed Postal Notes are valid. */
	public static @Nullable String sendTopic(ItemStack stack) {
		if (!isPostalNote(stack)) return null;
		PostalAddress address = stack.get(ModComponents.POSTAL_ADDRESS);
		return address == null || address.address().isEmpty() ? null : address.address();
	}

	/** Topic filter to listen on: a signed Postal Note, or a Void Address (signed or not). */
	public static @Nullable String receiveFilter(ItemStack stack) {
		if (!isNote(stack)) return null;
		PostalAddress address = stack.get(ModComponents.POSTAL_ADDRESS);
		if (stack.is(ModItems.VOID_ADDRESS)) {
			return address == null || address.address().isEmpty() ? VOID_DEFAULT : address.address();
		}
		return sendTopic(stack);
	}

	/** Address text for a note signed with the given name: Postal Notes cannot hold wildcards, so '#' and '+' are dropped. */
	public static String clean(String name, boolean voidAddress) {
		String address = name.trim();
		if (!voidAddress) address = address.replace("#", "").replace("+", "");
		return address;
	}

	public static @Nullable PostalAddress addressOf(ItemStack stack) {
		return stack.get(ModComponents.POSTAL_ADDRESS);
	}
}
