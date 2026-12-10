package com.pejoedev.mineqraftt.machine.entity;

import com.pejoedev.mineqraftt.item.ModComponents;
import com.pejoedev.mineqraftt.item.ModItems;
import com.pejoedev.mineqraftt.item.PostalAddress;
import com.pejoedev.mineqraftt.machine.Machine;
import com.pejoedev.mineqraftt.machine.MachineBlockEntity;
import com.pejoedev.mineqraftt.protocol.Addresses;
import net.minecraft.core.BlockPos;
import net.minecraft.core.component.DataComponents;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.storage.ValueInput;
import net.minecraft.world.level.storage.ValueOutput;

/**
 * Signs notes: the renamed Name Tag's name becomes the address, and the player who placed the Signer becomes the sender.
 * Signs on a rising redstone edge. The Name Tag is kept; signed notes go to the output slot.
 */
public class SignerBlockEntity extends MachineBlockEntity {
	private static final int NAME_TAG = 0, INPUT = 1, OUTPUT = 2;

	private String ownerName = "Unknown";
	private String ownerUuid = "";

	public SignerBlockEntity(BlockPos pos, BlockState state) {
		super(Machine.SIGNER, pos, state);
	}

	public void setOwner(Player player) {
		ownerName = player.getPlainTextName();
		ownerUuid = player.getUUID().toString();
		setChanged();
	}

	@Override
	public void onRedstone(ServerLevel level, int power, boolean wasPowered) {
		if (isRisingEdge(power, wasPowered)) sign();
	}

	private void sign() {
		ItemStack tag = getItem(NAME_TAG);
		ItemStack input = getItem(INPUT);
		if (!tag.is(Items.NAME_TAG) || !tag.has(DataComponents.CUSTOM_NAME) || !Addresses.isNote(input)) return;

		String address = Addresses.clean(tag.getHoverName().getString(), input.is(ModItems.VOID_ADDRESS));
		if (address.isEmpty()) return;

		ItemStack signed = input.copy();
		signed.set(ModComponents.POSTAL_ADDRESS, new PostalAddress(address, ownerName, ownerUuid));

		ItemStack output = getItem(OUTPUT);
		int move;
		if (output.isEmpty()) {
			move = signed.getCount();
			setItem(OUTPUT, signed);
		} else if (ItemStack.isSameItemSameComponents(output, signed)) {
			move = Math.min(signed.getCount(), output.getMaxStackSize() - output.getCount());
			output.grow(move);
		} else {
			return;
		}
		input.shrink(move);
		setChanged();
	}

	@Override
	protected void loadAdditional(ValueInput input) {
		super.loadAdditional(input);
		ownerName = input.getStringOr("owner_name", "Unknown");
		ownerUuid = input.getStringOr("owner_uuid", "");
	}

	@Override
	protected void saveAdditional(ValueOutput output) {
		super.saveAdditional(output);
		output.putString("owner_name", ownerName);
		output.putString("owner_uuid", ownerUuid);
	}
}
