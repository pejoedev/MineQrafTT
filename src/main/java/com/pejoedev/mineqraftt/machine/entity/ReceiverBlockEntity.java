package com.pejoedev.mineqraftt.machine.entity;

import com.google.gson.JsonObject;
import com.pejoedev.mineqraftt.machine.Machine;
import com.pejoedev.mineqraftt.machine.MachineBlockEntity;
import com.pejoedev.mineqraftt.machine.ReceiverBlock;
import com.pejoedev.mineqraftt.protocol.Addresses;
import com.pejoedev.mineqraftt.protocol.Messages;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.storage.ValueInput;
import net.minecraft.world.level.storage.ValueOutput;

/**
 * Listens on its note's address and reacts to payloads with a "message" field. With a "power" field (as the
 * Transmitter sends) it holds that redstone level until the next message (0 = off); without one it gives a short pulse.
 */
public class ReceiverBlockEntity extends MachineBlockEntity {
	/** The level set by the last message with a "power" field; a pulse falls back to it. */
	private int heldPower;
	public ReceiverBlockEntity(BlockPos pos, BlockState state) {
		super(Machine.RECEIVER, pos, state);
	}

	@Override
	public void serverTick(ServerLevel level) {
		keepSubscribed(Addresses.receiveFilter(getItem(0)));
	}

	@Override
	public void onMqttMessage(String topic, String payload) {
		if (isRemoved() || !(level instanceof ServerLevel serverLevel)) return;
		JsonObject message = Messages.parse(payload);
		if (message == null || !message.has(Messages.MESSAGE)) return;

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
