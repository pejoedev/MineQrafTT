package com.pejoedev.mineqraftt.machine.entity;

import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.pejoedev.mineqraftt.machine.Machine;
import com.pejoedev.mineqraftt.machine.MachineBlockEntity;
import com.pejoedev.mineqraftt.protocol.Addresses;
import com.pejoedev.mineqraftt.protocol.Messages;
import net.minecraft.core.BlockPos;
import net.minecraft.core.HolderGetter;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.protocol.game.ClientboundBlockEntityDataPacket;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.storage.ValueInput;
import net.minecraft.world.level.storage.ValueOutput;

/**
 * Shows the last text received on its address on all four sides. The text is the "text" or "chat" field,
 * a plain-text "message", or else the whole payload.
 */
public class BulletinBoardBlockEntity extends MachineBlockEntity {
	public static final int MAX_LENGTH = 120;

	private String text = "";

	public BulletinBoardBlockEntity(BlockPos pos, BlockState state) {
		super(Machine.BULLETIN_BOARD, pos, state);
	}

	public String text() {
		return text;
	}

	@Override
	public void serverTick(ServerLevel level) {
		keepSubscribed(Addresses.receiveFilter(getItem(0)));
	}

	@Override
	public void onMqttMessage(String topic, String payload) {
		if (isRemoved() || level == null) return;
		String shown = textOf(payload);
		if (shown.length() > MAX_LENGTH) shown = shown.substring(0, MAX_LENGTH) + "...";
		if (shown.equals(text)) return;
		text = shown;
		setChanged();
		level.sendBlockUpdated(worldPosition, getBlockState(), getBlockState(), Block.UPDATE_CLIENTS);
	}

	private static String textOf(String payload) {
		JsonObject message = Messages.parse(payload);
		if (message == null) return payload.trim();
		for (String field : new String[] {Messages.TEXT, Messages.CHAT, Messages.MESSAGE}) {
			JsonElement value = message.get(field);
			if (value != null && value.isJsonPrimitive()) return value.getAsString();
		}
		return payload.trim();
	}

	@Override
	protected void loadAdditional(ValueInput input) {
		super.loadAdditional(input);
		text = input.getStringOr("text", "");
	}

	@Override
	protected void saveAdditional(ValueOutput output) {
		super.saveAdditional(output);
		output.putString("text", text);
	}

	// Send the text to clients, for the renderer.
	@Override
	public ClientboundBlockEntityDataPacket getUpdatePacket() {
		return ClientboundBlockEntityDataPacket.create(this);
	}

	@Override
	public CompoundTag getUpdateTag(HolderGetter.Provider registries) {
		return saveCustomOnly(registries);
	}
}
