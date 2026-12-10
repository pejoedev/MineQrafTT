package com.pejoedev.mineqraftt.machine.entity;

import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.pejoedev.mineqraftt.machine.Machine;
import com.pejoedev.mineqraftt.machine.MachineBlockEntity;
import com.pejoedev.mineqraftt.machine.ReceiverBlock;
import com.pejoedev.mineqraftt.protocol.Addresses;
import com.pejoedev.mineqraftt.protocol.ItemText;
import com.pejoedev.mineqraftt.protocol.Messages;
import com.pejoedev.mineqraftt.protocol.PackageCodec;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.storage.ValueInput;
import net.minecraft.world.level.storage.ValueOutput;

/**
 * Listens on its note's address and reacts to payloads with a "message" field that passes the filter slot
 * (empty filter = any message). With a "power" field (as the Transmitter sends) it holds that redstone level until
 * the next message (0 = off); without one it gives a short pulse.
 */
public class ReceiverBlockEntity extends MachineBlockEntity {
	/** The level set by the last message with a "power" field; a pulse falls back to it. */
	private int heldPower;
	private static final int NOTE = 0, FILTER = 1;

	public ReceiverBlockEntity(BlockPos pos, BlockState state) {
		super(Machine.RECEIVER, pos, state);
	}

	@Override
	public void serverTick(ServerLevel level) {
		keepSubscribed(Addresses.receiveFilter(getItem(NOTE)));
	}

	@Override
	public void onMqttMessage(String topic, String payload) {
		if (isRemoved() || !(level instanceof ServerLevel serverLevel)) return;
		JsonObject message = Messages.parse(payload);
		if (message == null || !message.has(Messages.MESSAGE)) return;
		if (!passesFilter(message.get(Messages.MESSAGE), serverLevel)) return;

		BlockState state = getBlockState();
		if (!(state.getBlock() instanceof ReceiverBlock block)) return;
		int power = Messages.power(message);
		if (power < 0) {
			block.pulse(state, serverLevel, worldPosition);
		} else {
			heldPower = power;
			setChanged();
			block.setOutput(state, serverLevel, worldPosition, power);
		}
	}

	/**
	 * Empty filter: everything passes. Otherwise the message must be the same item with the same components
	 * (count ignored), or plain text equal to the item's custom name, id or short id.
	 */
	private boolean passesFilter(JsonElement message, ServerLevel level) {
		ItemStack filter = getItem(FILTER);
		if (filter.isEmpty()) return true;
		if (message.isJsonPrimitive() && message.getAsJsonPrimitive().isString()) {
			return ItemText.matches(filter, message.getAsString());
		}
		if (!message.isJsonObject()) return false;
		return PackageCodec.decode(message, level.registryAccess())
			.map(item -> ItemStack.isSameItemSameComponents(filter, item))
			.orElse(false);
	}

	public int heldPower() {
		return heldPower;
	}

	@Override
	protected void loadAdditional(ValueInput input) {
		super.loadAdditional(input);
		heldPower = input.getIntOr("held_power", 0);
	}

	@Override
	protected void saveAdditional(ValueOutput output) {
		super.saveAdditional(output);
		output.putInt("held_power", heldPower);
	}
}
