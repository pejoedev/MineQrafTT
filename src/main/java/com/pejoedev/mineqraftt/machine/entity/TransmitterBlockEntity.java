package com.pejoedev.mineqraftt.machine.entity;

import com.google.gson.JsonElement;
import com.google.gson.JsonNull;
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

/**
 * When its redstone input turns on or off: uses up one Postal Note and sends the message item (as JSON, never used up)
 * with the new power level (0 = off).
 */
public class TransmitterBlockEntity extends MachineBlockEntity {
	private static final int NOTE = 0, MESSAGE = 1;

	public TransmitterBlockEntity(BlockPos pos, BlockState state) {
		super(Machine.TRANSMITTER, pos, state);
	}

	@Override
	public void onRedstone(ServerLevel level, int power, boolean wasPowered) {
		if ((power > 0) == wasPowered || !MqttManager.isConnected()) return;
		ItemStack note = getItem(NOTE);
		String topic = Addresses.sendTopic(note);
		if (topic == null) return;

		ItemStack messageItem = getItem(MESSAGE);
		JsonElement message = messageItem.isEmpty() ? JsonNull.INSTANCE
			: PackageCodec.encode(messageItem.copyWithCount(1), level.registryAccess()).orElse(JsonNull.INSTANCE);
		MqttManager.publish(topic, Messages.signal(message, power, Addresses.addressOf(note)));
		note.shrink(1);
		setChanged();
	}
}
