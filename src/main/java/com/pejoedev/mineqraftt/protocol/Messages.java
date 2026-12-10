package com.pejoedev.mineqraftt.protocol;

import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import com.pejoedev.mineqraftt.item.PostalAddress;
import org.jspecify.annotations.Nullable;

/**
 * The JSON messages the blocks exchange. Every payload is one JSON object; its fields say what it is:
 * <pre>
 * Transmitter -> Receiver   {"message":{item json} or null,"power":15,"sender":{"name":"Steve","uuid":"..."}}  (power 0 = off)
 * Logger                    {"redstone":7,"sender":{...}}
 * Package Depot -> PO Box   {"package":{item json},"id":"&lt;uuid&gt;","sender":{...}}
 * PO Box -> Package Depot   {"ack":"&lt;package id&gt;","box":"&lt;box id&gt;"}
 * Inventory Scanner         {"inventory":{"up":{"block":"minecraft:chest","items":[{"slot":0,"item":{...}}]}},"sender":{...}}
 * your code -> Speaker      {"chat":"hello","name":"Bot"}
 * your code -> Bulletin Board  {"text":"hello"}
 * Fax Machine -> Fax Machine  {"fax":{item json} or "text","fax_id":"...","sender":{...}}
 * Package Depot -> PO Box   {"granted":"&lt;package id&gt;","box":"&lt;box id&gt;"}
 * </pre>
 * Receivers only react to payloads with a "message" field.
 */
public final class Messages {
	public static final String MESSAGE = "message";
	public static final String POWER = "power";
	public static final String REDSTONE = "redstone";
	public static final String PACKAGE = "package";
	public static final String ID = "id";
	public static final String ACK = "ack";
	public static final String GRANTED = "granted";
	public static final String BOX = "box";
	public static final String SENDER = "sender";
	public static final String INVENTORY = "inventory";
	public static final String CHAT = "chat";
	public static final String NAME = "name";
	public static final String TEXT = "text";
	public static final String FAX = "fax";
	public static final String FAX_ID = "fax_id";

	private Messages() {}

	/** {@code message} is the message item as JSON, or JsonNull for an empty message slot. */
	public static String signal(JsonElement message, int power, @Nullable PostalAddress from) {
		JsonObject o = new JsonObject();
		o.add(MESSAGE, message);
		o.addProperty(POWER, power);
		addSender(o, from);
		return o.toString();
	}

	public static String redstone(int power, @Nullable PostalAddress from) {
		JsonObject o = new JsonObject();
		o.addProperty(REDSTONE, power);
		addSender(o, from);
		return o.toString();
	}

	public static String pack(JsonElement item, String id, @Nullable PostalAddress from) {
		JsonObject o = new JsonObject();
		o.add(PACKAGE, item);
		o.addProperty(ID, id);
		addSender(o, from);
		return o.toString();
	}

	public static String inventory(JsonObject sides, @Nullable PostalAddress from) {
		JsonObject o = new JsonObject();
		o.add(INVENTORY, sides);
		addSender(o, from);
		return o.toString();
	}

	public static String fax(JsonElement document, String faxId, @Nullable PostalAddress from) {
		JsonObject o = new JsonObject();
		o.add(FAX, document);
		o.addProperty(FAX_ID, faxId);
		addSender(o, from);
		return o.toString();
	}

	/** Name of the "sender" of a payload, or null. */
	public static @Nullable String senderName(JsonObject o) {
		JsonElement sender = o.get(SENDER);
		return sender != null && sender.isJsonObject() ? string(sender.getAsJsonObject(), NAME) : null;
	}

	public static String ack(String packageId, String boxId) {
		JsonObject o = new JsonObject();
		o.addProperty(ACK, packageId);
		o.addProperty(BOX, boxId);
		return o.toString();
	}

	public static String granted(String packageId, String boxId) {
		JsonObject o = new JsonObject();
		o.addProperty(GRANTED, packageId);
		o.addProperty(BOX, boxId);
		return o.toString();
	}

	private static void addSender(JsonObject o, @Nullable PostalAddress from) {
		if (from == null) return;
		JsonObject sender = new JsonObject();
		sender.addProperty("name", from.senderName());
		sender.addProperty("uuid", from.senderUuid());
		o.add(SENDER, sender);
	}

	/** Readable text of a payload: its "text" or "chat" field, a text "message", or else the whole payload. */
	public static String textOf(String payload) {
		JsonObject message = parse(payload);
		if (message != null) {
			for (String field : new String[] {TEXT, CHAT, MESSAGE}) {
				JsonElement value = message.get(field);
				if (value != null && value.isJsonPrimitive()) return value.getAsString();
			}
		}
		return payload.trim();
	}

	/** The payload as a JSON object, or null if it is not one. */
	public static @Nullable JsonObject parse(String payload) {
		try {
			JsonElement e = JsonParser.parseString(payload);
			return e.isJsonObject() ? e.getAsJsonObject() : null;
		} catch (RuntimeException e) {
			return null;
		}
	}

	public static @Nullable String string(JsonObject o, String field) {
		JsonElement e = o.get(field);
		return e != null && e.isJsonPrimitive() ? e.getAsString() : null;
	}

	/** Power from a "power" field, clamped to 0-15; -1 when missing or not a number. */
	public static int power(JsonObject o) {
		JsonElement e = o.get(POWER);
		if (e != null && e.isJsonPrimitive() && e.getAsJsonPrimitive().isNumber()) {
			return Math.clamp(e.getAsInt(), 0, 15);
		}
		return -1;
	}
}
