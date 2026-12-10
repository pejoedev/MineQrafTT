package com.pejoedev.mineqraftt.machine.entity;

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
		if (seenIds.contains(packageId) || !hasEmptyOutput()) return;
		Optional<ItemStack> stack = PackageCodec.decode(message.get(Messages.PACKAGE), level.registryAccess());
		if (stack.isEmpty() || stack.get().isEmpty()) return;

		remember(packageId);
		offers.put(packageId, new Offer(stack.get(), level.getGameTime() + OFFER_TICKS));
		MqttManager.publishRaw(topic, Messages.ack(packageId, boxId));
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
