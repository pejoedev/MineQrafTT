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

/** When its redstone input turns on or off: uses up one Postal Note and sends the new power level (0 = off). */
public class TransmitterBlockEntity extends MachineBlockEntity {
	public TransmitterBlockEntity(BlockPos pos, BlockState state) {
		super(Machine.TRANSMITTER, pos, state);
	}

	@Override
	public void onRedstone(ServerLevel level, int power, boolean wasPowered) {
		if ((power > 0) == wasPowered || !MqttManager.isConnected()) return;
		ItemStack note = getItem(0);
		String topic = Addresses.sendTopic(note);
		if (topic == null) return;

		MqttManager.publish(topic, Messages.signal(power, Addresses.addressOf(note)));
		note.shrink(1);
		setChanged();
	}
}
