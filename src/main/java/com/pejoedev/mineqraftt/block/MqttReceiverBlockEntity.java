package com.pejoedev.mineqraftt.block;

import com.pejoedev.mineqraftt.mqtt.MqttListener;
import com.pejoedev.mineqraftt.mqtt.MqttManager;
import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.state.BlockState;
import org.jspecify.annotations.Nullable;

public class MqttReceiverBlockEntity extends MqttBlockEntity implements MqttListener {
	/** The topic this receiver is currently subscribed to, or null when not subscribed. */
	private @Nullable String subscribedTopic;

	public MqttReceiverBlockEntity(BlockPos pos, BlockState state) {
		super(ModBlocks.RECEIVER_BLOCK_ENTITY, pos, state);
	}

	/** Server tick: keeps the subscription in step with the item in the topic slot. */
	public static void serverTick(Level level, BlockPos pos, BlockState state, MqttReceiverBlockEntity be) {
		String topic = be.getTopic();
		if (topic.isEmpty()) topic = null;
		if (topic == null ? be.subscribedTopic == null : topic.equals(be.subscribedTopic)) return;

		if (topic == null) {
			MqttManager.unregister(be);
		} else {
			MqttManager.register(be, topic);
		}
		be.subscribedTopic = topic;
	}

	@Override
	public void onMqttMessage(String topic, String payload) {
		if (isRemoved() || !(level instanceof ServerLevel serverLevel)) return;
		String expected = getMessage();
		if (expected.isEmpty() || expected.equals(payload)) {
			BlockState state = getBlockState();
			if (state.getBlock() instanceof MqttReceiverBlock block) {
				block.pulse(state, serverLevel, worldPosition);
			}
		}
	}

	@Override
	public void setRemoved() {
		super.setRemoved();
		if (subscribedTopic != null) {
			MqttManager.unregister(this);
			subscribedTopic = null;
		}
	}

	@Override
	protected boolean isReceiver() {
		return true;
	}

	@Override
	protected Component getDefaultName() {
		return Component.translatable("block.mineqraftt.mqtt_receiver");
	}
}
