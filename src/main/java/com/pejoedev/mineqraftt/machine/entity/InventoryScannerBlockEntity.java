package com.pejoedev.mineqraftt.machine.entity;

import com.google.gson.JsonArray;
import com.google.gson.JsonObject;
import com.pejoedev.mineqraftt.machine.Machine;
import com.pejoedev.mineqraftt.machine.MachineBlockEntity;
import com.pejoedev.mineqraftt.mqtt.MqttManager;
import com.pejoedev.mineqraftt.protocol.Addresses;
import com.pejoedev.mineqraftt.protocol.Messages;
import com.pejoedev.mineqraftt.protocol.PackageCodec;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.Container;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.state.BlockState;

/**
 * On a rising redstone edge, sends the contents of every container touching it (per side) to its note's address.
 * The note is not used up.
 */
public class InventoryScannerBlockEntity extends MachineBlockEntity {
	public InventoryScannerBlockEntity(BlockPos pos, BlockState state) {
		super(Machine.INVENTORY_SCANNER, pos, state);
	}

	@Override
	public void onRedstone(ServerLevel level, int power, boolean wasPowered) {
		if (!isRisingEdge(power, wasPowered)) return;
		ItemStack note = getItem(0);
		String topic = Addresses.sendTopic(note);
		if (topic == null) return;

		JsonObject sides = new JsonObject();
		for (Direction direction : Direction.values()) {
			BlockPos neighbour = worldPosition.relative(direction);
			if (!(level.getBlockEntity(neighbour) instanceof Container container)) continue;

			JsonArray items = new JsonArray();
			for (int slot = 0; slot < container.getContainerSize(); slot++) {
				ItemStack stack = container.getItem(slot);
				if (stack.isEmpty()) continue;
				int index = slot;
				PackageCodec.encode(stack, level.registryAccess()).ifPresent(json -> {
					JsonObject entry = new JsonObject();
					entry.addProperty("slot", index);
					entry.add("item", json);
					items.add(entry);
				});
			}
			JsonObject side = new JsonObject();
			side.addProperty("block", BuiltInRegistries.BLOCK.getKey(level.getBlockState(neighbour).getBlock()).toString());
			side.add("items", items);
			sides.add(direction.getSerializedName(), side);
		}
		MqttManager.publish(topic, Messages.inventory(sides, Addresses.addressOf(note)));
	}
}
