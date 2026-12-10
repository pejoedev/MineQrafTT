package com.pejoedev.mineqraftt.machine.entity;

import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.pejoedev.mineqraftt.machine.Documents;
import com.pejoedev.mineqraftt.machine.Machine;
import com.pejoedev.mineqraftt.machine.MachineBlockEntity;
import com.pejoedev.mineqraftt.mqtt.MqttManager;
import com.pejoedev.mineqraftt.protocol.Addresses;
import com.pejoedev.mineqraftt.protocol.Messages;
import com.pejoedev.mineqraftt.protocol.PackageCodec;
import net.minecraft.core.BlockPos;
import net.minecraft.core.component.DataComponents;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.component.WrittenBookContent;
import net.minecraft.world.level.block.state.BlockState;
import org.jspecify.annotations.Nullable;

import java.util.UUID;

/**
 * On a rising redstone edge, sends a copy of its document to its note's address; the original and the note stay.
 * Every other Fax Machine on that address prints a copy onto one of its Paper. Like the vanilla book copying recipe,
 * a copy of a copy of a written book can't be copied again. Plain-text faxes are printed as a written book.
 */
public class FaxMachineBlockEntity extends MachineBlockEntity {
	public static final int STATUS_SENT = 1, STATUS_PRINTED = 2, STATUS_NO_PAPER = 3, STATUS_NO_ROOM = 4,
		STATUS_OFFLINE = 5, STATUS_CANT_COPY = 6;
	public static final int STATUS_COUNT = 7;
	private static final int ADDRESS = 0, DOCUMENT = 1, PAPER = 2;
	/** Written book generations: 0 original, 1 copy, 2 copy of a copy (can't be copied). */
	private static final int MAX_COPYABLE_GENERATION = 1;

	/** Identifies this machine's own faxes, so it does not print what it just sent. */
	private final String faxId = UUID.randomUUID().toString();

	public FaxMachineBlockEntity(BlockPos pos, BlockState state) {
		super(Machine.FAX_MACHINE, pos, state);
	}

	@Override
	public void serverTick(ServerLevel level) {
		keepSubscribed(Addresses.receiveFilter(getItem(ADDRESS)));
	}

	@Override
	public void onRedstone(ServerLevel level, int power, boolean wasPowered) {
		if (!isRisingEdge(power, wasPowered)) return;
		ItemStack note = getItem(ADDRESS);
		ItemStack document = getItem(DOCUMENT);
		String topic = Addresses.sendTopic(note);
		if (topic == null || document.isEmpty()) return;

		WrittenBookContent written = document.get(DataComponents.WRITTEN_BOOK_CONTENT);
		if (written != null && written.generation() > MAX_COPYABLE_GENERATION) {
			setStatus(STATUS_CANT_COPY);
			return;
		}
		if (!MqttManager.isConnected()) {
			setStatus(STATUS_OFFLINE);
			return;
		}
		PackageCodec.encode(document.copyWithCount(1), level.registryAccess()).ifPresent(json -> {
			MqttManager.publish(topic, Messages.fax(json, faxId, Addresses.addressOf(note)));
			setStatus(STATUS_SENT);
		});
	}

	@Override
	public void onMqttMessage(String topic, String payload) {
		if (isRemoved() || !(level instanceof ServerLevel serverLevel)) return;
		JsonObject message = Messages.parse(payload);
		if (message == null || !message.has(Messages.FAX) || faxId.equals(Messages.string(message, Messages.FAX_ID))) return;

		ItemStack printed = print(message, serverLevel);
		if (printed == null) return;
		if (!getItem(PAPER).is(Items.PAPER)) {
			setStatus(STATUS_NO_PAPER);
			return;
		}
		if (!hasEmptyOutput()) {
			setStatus(STATUS_NO_ROOM);
			return;
		}
		getItem(PAPER).shrink(1);
		insertIntoOutputs(printed);
		setStatus(STATUS_PRINTED);
	}

	/** The copy to print, or null if the fax is not a document (a fax never prints anything else). */
	private static @Nullable ItemStack print(JsonObject message, ServerLevel level) {
		JsonElement fax = message.get(Messages.FAX);
		if (fax.isJsonPrimitive()) {
			String sender = Messages.senderName(message);
			return Documents.writtenBook("Fax", sender != null ? sender : "MQTT", fax.getAsString());
		}
		ItemStack document = PackageCodec.decode(fax, level.registryAccess()).orElse(ItemStack.EMPTY);
		if (!Documents.isDocument(document)) return null;
		ItemStack copy = document.copyWithCount(1);
		WrittenBookContent written = copy.get(DataComponents.WRITTEN_BOOK_CONTENT);
		if (written != null) {
			if (written.generation() > MAX_COPYABLE_GENERATION) return null;
			copy.set(DataComponents.WRITTEN_BOOK_CONTENT, written.craftCopy());
		}
		return copy;
	}
}
