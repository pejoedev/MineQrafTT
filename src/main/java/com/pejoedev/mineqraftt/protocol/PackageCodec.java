package com.pejoedev.mineqraftt.protocol;

import com.google.gson.JsonArray;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.mojang.serialization.JsonOps;
import com.pejoedev.mineqraftt.MineQrafTT;
import com.pejoedev.mineqraftt.item.ModComponents;
import com.pejoedev.mineqraftt.item.ModItems;
import net.minecraft.core.HolderGetter;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.Identifier;
import net.minecraft.world.item.ItemStack;

import java.util.Map;
import java.util.Optional;
import java.util.Set;

/**
 * Item stacks to and from JSON, in Minecraft's own item format, so contents of shulker boxes and bundles,
 * enchantments and names all travel along. Items from mods that are not installed become Reality Shards.
 */
public final class PackageCodec {
	private static final Set<String> STACK_KEYS = Set.of("id", "count", "components");

	private PackageCodec() {}

	public static Optional<JsonElement> encode(ItemStack stack, HolderGetter.Provider registries) {
		return ItemStack.CODEC.encodeStart(registries.createSerializationContext(JsonOps.INSTANCE), stack)
			.resultOrPartial(error -> MineQrafTT.LOGGER.warn("Could not convert {} to JSON: {}", stack, error));
	}

	public static Optional<ItemStack> decode(JsonElement json, HolderGetter.Provider registries) {
		JsonElement fixed = replaceUnknown(json.deepCopy());
		return ItemStack.CODEC.parse(registries.createSerializationContext(JsonOps.INSTANCE), fixed)
			.resultOrPartial(error -> MineQrafTT.LOGGER.warn("Received a package that could not be read: {}", error));
	}

	/**
	 * Walks the JSON. Every object that looks like an item stack and names an unknown item is replaced by a
	 * Reality Shard remembering it; unknown components on known items are dropped.
	 */
	private static JsonElement replaceUnknown(JsonElement element) {
		if (element.isJsonArray()) {
			JsonArray array = element.getAsJsonArray();
			for (int i = 0; i < array.size(); i++) array.set(i, replaceUnknown(array.get(i)));
			return array;
		}
		if (!element.isJsonObject()) return element;

		JsonObject object = element.getAsJsonObject();
		if (looksLikeStack(object)) {
			Identifier id = Identifier.tryParse(object.get("id").getAsString());
			if (id == null || !BuiltInRegistries.ITEM.containsKey(id)) {
				return shardFor(object);
			}
			if (object.has("components") && object.get("components").isJsonObject()) {
				JsonObject components = object.getAsJsonObject("components");
				components.keySet().removeIf(key -> {
					Identifier type = Identifier.tryParse(key.startsWith("!") ? key.substring(1) : key);
					return type == null || !BuiltInRegistries.DATA_COMPONENT_TYPE.containsKey(type);
				});
			}
		}
		for (Map.Entry<String, JsonElement> entry : object.entrySet()) {
			entry.setValue(replaceUnknown(entry.getValue()));
		}
		return object;
	}

	private static boolean looksLikeStack(JsonObject object) {
		JsonElement id = object.get("id");
		return id != null && id.isJsonPrimitive() && id.getAsJsonPrimitive().isString() && STACK_KEYS.containsAll(object.keySet());
	}

	private static JsonObject shardFor(JsonObject original) {
		String itemId = original.get("id").getAsString();
		int count = 1;
		if (original.has("count") && original.get("count").isJsonPrimitive()) {
			count = Math.clamp(original.get("count").getAsInt(), 1, ModItems.REALITY_SHARD.getDefaultMaxStackSize());
		}
		JsonObject data = new JsonObject();
		data.addProperty("item", itemId);
		data.addProperty("original", original.toString());
		JsonObject components = new JsonObject();
		components.add(BuiltInRegistries.DATA_COMPONENT_TYPE.getKey(ModComponents.REALITY_SHARD).toString(), data);

		JsonObject shard = new JsonObject();
		shard.addProperty("id", BuiltInRegistries.ITEM.getKey(ModItems.REALITY_SHARD).toString());
		shard.addProperty("count", count);
		shard.add("components", components);
		return shard;
	}
}
