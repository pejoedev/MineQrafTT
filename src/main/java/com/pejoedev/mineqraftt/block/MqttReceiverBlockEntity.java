package com.pejoedev.mineqraftt.block;

import com.google.gson.JsonElement;
import com.pejoedev.mineqraftt.ItemJson;
import com.pejoedev.mineqraftt.ItemNames;
import com.pejoedev.mineqraftt.mqtt.MqttListener;
import com.pejoedev.mineqraftt.mqtt.MqttManager;
import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.state.BlockState;
import org.jspecify.annotations.Nullable;

import java.util.Optional;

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
		if (matches(payload, serverLevel)) {
			BlockState state = getBlockState();
			if (state.getBlock() instanceof MqttReceiverBlock block) {
				block.pulse(state, serverLevel, worldPosition);
			}
		}
	}

	/**
	 * Payloads without a "message" field are always ignored. With the field: an empty message slot matches anything;
	 * otherwise the field must hold the same item with the same components (count ignored). For other MQTT clients the
	 * field may also be plain text equal to the item's custom name or id ("oak_planks" or "minecraft:oak_planks").
	 */
	private boolean matches(String payload, ServerLevel level) {
		Optional<JsonElement> field = ItemJson.readMessageField(payload);
		if (field.isEmpty()) return false;

		ItemStack expected = getItem(MESSAGE_SLOT);
		if (expected.isEmpty()) return true;

		JsonElement message = field.get();
		if (message.isJsonPrimitive() && message.getAsJsonPrimitive().isString()) {
			String text = message.getAsString().trim();
			return text.equals(ItemNames.of(expected)) || text.equals(ItemNames.fullId(expected));
		}
		return ItemJson.readItem(message, level.registryAccess())
			.map(received -> ItemStack.isSameItemSameComponents(expected, received))
			.orElse(false);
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
