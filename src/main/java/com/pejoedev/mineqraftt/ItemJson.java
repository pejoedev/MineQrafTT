package com.pejoedev.mineqraftt;

import com.google.gson.JsonElement;
import com.google.gson.JsonNull;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import com.mojang.serialization.JsonOps;
import net.minecraft.core.HolderGetter;
import net.minecraft.world.item.ItemStack;

import java.util.Optional;

/**
 * The MQTT message format: a JSON object whose "message" field holds the item in Minecraft's own item format, e.g.
 * {"message":{"id":"minecraft:diamond_sword","count":1,"components":{"minecraft:enchantments":{"minecraft:sharpness":5}}}}.
 * Enchantments, custom names and other components are kept. An empty slot is sent as {"message":null}.
 */
public final class ItemJson {
	public static final String MESSAGE_FIELD = "message";

	private ItemJson() {}

	/** Builds the payload sent by a transmitter. */
	public static String toMessage(ItemStack stack, HolderGetter.Provider registries) {
		JsonObject root = new JsonObject();
		root.add(MESSAGE_FIELD, toJson(stack, registries));
		return root.toString();
	}

	private static JsonElement toJson(ItemStack stack, HolderGetter.Provider registries) {
		if (stack.isEmpty()) return JsonNull.INSTANCE;
		return ItemStack.CODEC.encodeStart(registries.createSerializationContext(JsonOps.INSTANCE), stack)
			.resultOrPartial(error -> MineQrafTT.LOGGER.warn("Could not convert {} to JSON: {}", stack, error))
			.orElse(JsonNull.INSTANCE);
	}

	/** The "message" field of a payload; empty if the payload is not a JSON object or has no such field. */
	public static Optional<JsonElement> readMessageField(String payload) {
		try {
			JsonElement root = JsonParser.parseString(payload);
			if (root.isJsonObject() && root.getAsJsonObject().has(MESSAGE_FIELD)) {
				return Optional.of(root.getAsJsonObject().get(MESSAGE_FIELD));
			}
		} catch (RuntimeException ignored) { // not JSON
		}
		return Optional.empty();
	}

	/** Reads an item from the JSON of a "message" field; empty if it is not a valid item. */
	public static Optional<ItemStack> readItem(JsonElement json, HolderGetter.Provider registries) {
		return ItemStack.CODEC.parse(registries.createSerializationContext(JsonOps.INSTANCE), json).result();
	}
}
