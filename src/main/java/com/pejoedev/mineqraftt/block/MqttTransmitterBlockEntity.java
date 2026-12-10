package com.pejoedev.mineqraftt.block;

import com.pejoedev.mineqraftt.ItemJson;
import com.pejoedev.mineqraftt.mqtt.MqttManager;
import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.minecraft.world.level.block.state.BlockState;

public class MqttTransmitterBlockEntity extends MqttBlockEntity {
	public MqttTransmitterBlockEntity(BlockPos pos, BlockState state) {
		super(ModBlocks.TRANSMITTER_BLOCK_ENTITY, pos, state);
	}

	/** Publishes {"message": item JSON} ({"message": null} for an empty slot), if a topic is set. */
	public void send() {
		String topic = getTopic();
		if (!topic.isEmpty() && level != null) {
			MqttManager.publish(topic, ItemJson.toMessage(getItem(MESSAGE_SLOT), level.registryAccess()));
		}
	}

	@Override
	protected boolean isReceiver() {
		return false;
	}

	@Override
	protected Component getDefaultName() {
		return Component.translatable("block.mineqraftt.mqtt_transmitter");
	}
}
