package com.pejoedev.mineqraftt.machine.entity;

import com.google.gson.JsonObject;
import com.pejoedev.mineqraftt.MineQrafTT;
import com.pejoedev.mineqraftt.item.PostalAddress;
import com.pejoedev.mineqraftt.machine.Machine;
import com.pejoedev.mineqraftt.machine.MachineBlockEntity;
import com.pejoedev.mineqraftt.mqtt.MqttManager;
import com.pejoedev.mineqraftt.protocol.Addresses;
import com.pejoedev.mineqraftt.protocol.Messages;
import com.pejoedev.mineqraftt.protocol.PackageCodec;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;

import java.util.HashMap;
import java.util.LinkedHashSet;
import java.util.Map;
import java.util.Optional;
import java.util.UUID;

/**
 * Listens for packages on its note's address. When one arrives and there is room, it answers with an "ack";
 * the items are put in the output slots once the depot grants the package to this box. Package ids are
 * remembered so the same package is never received twice. If powered when a package arrives, one note is destroyed.
 * With a Sealed Postal Note, only packages from the player who signed that note are accepted.
 */
public class PoBoxBlockEntity extends MachineBlockEntity {
	private static final int NOTE = 0;
	private static final int OFFER_TICKS = 200;
	private static final int REMEMBERED_IDS = 256;

	private record Offer(ItemStack stack, long expiresAt) {}

	private final String boxId = UUID.randomUUID().toString();
	private final LinkedHashSet<String> seenIds = new LinkedHashSet<>();
	private final Map<String, Offer> offers = new HashMap<>();

	public PoBoxBlockEntity(BlockPos pos, BlockState state) {
		super(Machine.PO_BOX, pos, state);
	}

	/** How full the mail slots are, like a chest: 0 when empty, 15 when every slot is full. */
	@Override
	public int comparatorSignal() {
		float fullness = 0;
		int slots = 0;
		for (int i = 0; i < getContainerSize(); i++) {
			if (i == NOTE) continue;
			slots++;
			ItemStack stack = getItem(i);
			if (!stack.isEmpty()) fullness += (float) stack.getCount() / stack.getMaxStackSize();
		}
		if (fullness == 0) return 0;
		return Math.min(15, 1 + (int) (fullness / slots * 14));
	}

	@Override
	public void serverTick(ServerLevel level) {
		keepSubscribed(Addresses.receiveFilter(getItem(NOTE)));
		long now = level.getGameTime();
		offers.values().removeIf(offer -> now > offer.expiresAt());
	}

	@Override
	public void onMqttMessage(String topic, String payload) {
		if (isRemoved() || !(level instanceof ServerLevel serverLevel)) return;
		JsonObject message = Messages.parse(payload);
		if (message == null) return;

		String packageId = Messages.string(message, Messages.ID);
		if (message.has(Messages.PACKAGE) && packageId != null) {
			offer(serverLevel, topic, packageId, message);
		} else if (boxId.equals(Messages.string(message, Messages.BOX))) {
			String granted = Messages.string(message, Messages.GRANTED);
			if (granted != null) receive(serverLevel, granted);
		}
	}

	private void offer(ServerLevel level, String topic, String packageId, JsonObject message) {
		if (seenIds.contains(packageId)) return; // also skips the box's own echo of a package it already took
		if (!hasEmptyOutput()) {
			skipped(packageId, "no empty mail slot");
			return;
		}
		if (!acceptsSender(message)) {
			skipped(packageId, "its sender is not the signer of this box's Sealed Postal Note");
			return;
		}
		Optional<ItemStack> stack = PackageCodec.decode(message.get(Messages.PACKAGE), level.registryAccess());
		if (stack.isEmpty() || stack.get().isEmpty()) {
			skipped(packageId, "the package could not be read");
			return;
		}

		remember(packageId);
		offers.put(packageId, new Offer(stack.get(), level.getGameTime() + OFFER_TICKS));
		MqttManager.publishRaw(topic, Messages.ack(packageId, boxId));
	}

	private void skipped(String packageId, String reason) {
		MineQrafTT.LOGGER.info("PO Box at {} skipped package {}: {}", worldPosition.toShortString(), packageId, reason);
	}

	/** A box with a Sealed Postal Note only accepts packages from the player who signed that note. */
	private boolean acceptsSender(JsonObject message) {
		ItemStack note = getItem(NOTE);
		if (!Addresses.isSealed(note)) return true;
		PostalAddress address = Addresses.addressOf(note);
		JsonObject sender = message.has(Messages.SENDER) && message.get(Messages.SENDER).isJsonObject()
			? message.getAsJsonObject(Messages.SENDER) : null;
		return address != null && sender != null && address.senderUuid().equals(Messages.string(sender, "uuid"));
	}

	private void receive(ServerLevel level, String packageId) {
		Offer offer = offers.remove(packageId);
		if (offer == null) return;
		ItemStack left = insertIntoOutputs(offer.stack());
		if (!left.isEmpty()) {
			Block.popResource(level, worldPosition.above(), left);
		}
		if (level.hasNeighborSignal(worldPosition)) {
			getItem(NOTE).shrink(1);
		}
		setChanged();
	}

	private void remember(String packageId) {
		seenIds.add(packageId);
		if (seenIds.size() > REMEMBERED_IDS) {
			seenIds.remove(seenIds.iterator().next());
		}
	}
}
