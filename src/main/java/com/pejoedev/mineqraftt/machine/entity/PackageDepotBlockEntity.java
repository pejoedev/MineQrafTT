package com.pejoedev.mineqraftt.machine.entity;

import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.pejoedev.mineqraftt.machine.Machine;
import com.pejoedev.mineqraftt.machine.MachineBlockEntity;
import com.pejoedev.mineqraftt.mqtt.MqttManager;
import com.pejoedev.mineqraftt.protocol.Addresses;
import com.pejoedev.mineqraftt.protocol.Messages;
import com.pejoedev.mineqraftt.protocol.PackageCodec;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.state.BlockState;
import org.jspecify.annotations.Nullable;

import java.util.Optional;
import java.util.UUID;

/**
 * On a rising redstone edge, sends its package to the note's address and waits for a PO Box to answer.
 * The first PO Box that answers is granted the package; only then are the package and one note used up.
 * Without an answer within {@link #TIMEOUT_TICKS} nothing is used up.
 */
public class PackageDepotBlockEntity extends MachineBlockEntity {
	public static final int STATUS_WAITING = 1, STATUS_DELIVERED = 2, STATUS_NO_ANSWER = 3, STATUS_OFFLINE = 4;
	public static final int STATUS_COUNT = 5;
	private static final int PACKAGE = 0, NOTE = 1;
	private static final int TIMEOUT_TICKS = 200;

	private record Pending(String id, ItemStack sent, long expiresAt) {}

	private @Nullable Pending pending;

	public PackageDepotBlockEntity(BlockPos pos, BlockState state) {
		super(Machine.PACKAGE_DEPOT, pos, state);
	}

	@Override
	public void onRedstone(ServerLevel level, int power, boolean wasPowered) {
		if (!isRisingEdge(power, wasPowered) || pending != null) return;
		ItemStack pack = getItem(PACKAGE);
		ItemStack note = getItem(NOTE);
		String topic = Addresses.sendTopic(note);
		if (pack.isEmpty() || topic == null) return;
		if (!MqttManager.isConnected()) {
			setStatus(STATUS_OFFLINE);
			return;
		}

		Optional<JsonElement> json = PackageCodec.encode(pack, level.registryAccess());
		if (json.isEmpty()) return;
		String id = UUID.randomUUID().toString();
		pending = new Pending(id, pack.copy(), level.getGameTime() + TIMEOUT_TICKS);
		keepSubscribed(topic); // to hear the PO Box's answer
		MqttManager.publish(topic, Messages.pack(json.get(), id, Addresses.addressOf(note)));
		setStatus(STATUS_WAITING);
	}

	/** 7 while waiting for a PO Box, 15 once delivered (until the next send), 0 otherwise. */
	@Override
	public int comparatorSignal() {
		return switch (status) {
			case STATUS_WAITING -> 7;
			case STATUS_DELIVERED -> 15;
			default -> 0;
		};
	}

	@Override
	public void serverTick(ServerLevel level) {
		if (pending != null && level.getGameTime() > pending.expiresAt()) {
			finish(STATUS_NO_ANSWER);
		}
	}

	@Override
	public void onMqttMessage(String topic, String payload) {
		if (pending == null) return;
		JsonObject message = Messages.parse(payload);
		if (message == null || !pending.id().equals(Messages.string(message, Messages.ACK))) return;
		String box = Messages.string(message, Messages.BOX);
		if (box == null) return;

		// Only hand the package over if it is still exactly what was sent (a player may have taken it out).
		ItemStack pack = getItem(PACKAGE);
		ItemStack note = getItem(NOTE);
		if (!ItemStack.matches(pack, pending.sent()) || Addresses.sendTopic(note) == null) {
			finish(STATUS_NO_ANSWER);
			return;
		}

		MqttManager.publishRaw(topic, Messages.granted(pending.id(), box));
		setItem(PACKAGE, ItemStack.EMPTY);
		note.shrink(1);
		finish(STATUS_DELIVERED);
	}

	private void finish(int status) {
		pending = null;
		keepSubscribed(null);
		setStatus(status);
	}
}
