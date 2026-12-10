package com.pejoedev.mineqraftt.machine.entity;

import com.pejoedev.mineqraftt.machine.Machine;
import com.pejoedev.mineqraftt.machine.MachineBlockEntity;
import com.pejoedev.mineqraftt.mqtt.MqttManager;
import com.pejoedev.mineqraftt.protocol.Addresses;
import com.pejoedev.mineqraftt.protocol.Messages;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.state.BlockState;

/**
 * Sends every change in redstone level to its note's address, for your own code to read.
 * The note is not used up. Receivers ignore these messages (they have no "message" field).
 */
public class LoggerBlockEntity extends MachineBlockEntity {
	private int lastPower = -1;

	public LoggerBlockEntity(BlockPos pos, BlockState state) {
		super(Machine.LOGGER, pos, state);
	}

	@Override
	public void onRedstone(ServerLevel level, int power, boolean wasPowered) {
		if (power == lastPower) return;
		lastPower = power;
		ItemStack note = getItem(0);
		String topic = Addresses.sendTopic(note);
		if (topic != null) {
			MqttManager.publish(topic, Messages.redstone(power, Addresses.addressOf(note)));
		}
	}
}
