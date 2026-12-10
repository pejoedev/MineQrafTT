package com.pejoedev.mineqraftt.machine.entity;

import com.pejoedev.mineqraftt.machine.Documents;
import com.pejoedev.mineqraftt.machine.Machine;
import com.pejoedev.mineqraftt.machine.MachineBlockEntity;
import com.pejoedev.mineqraftt.machine.WritingStationBlock;
import com.pejoedev.mineqraftt.protocol.Addresses;
import com.pejoedev.mineqraftt.protocol.Messages;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.component.DataComponents;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.network.Filterable;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.component.WritableBookContent;
import net.minecraft.world.level.block.state.BlockState;

import java.util.ArrayList;
import java.util.List;

/**
 * Writes every message received on its address as new pages in a Book and Quill. When the book slot is empty it
 * makes a new Book and Quill from a Book, an Ink Sac and a Feather. A full book (100 pages) can be taken by a hopper.
 */
public class WritingStationBlockEntity extends MachineBlockEntity {
	public static final int ADDRESS = 0, BOOK = 1, INK = 2, FEATHER = 3, WRITING = 4;

	public WritingStationBlockEntity(BlockPos pos, BlockState state) {
		super(Machine.WRITING_STATION, pos, state);
	}

	@Override
	public void serverTick(ServerLevel level) {
		keepSubscribed(Addresses.receiveFilter(getItem(ADDRESS)));
		if (getItem(WRITING).isEmpty()) craftBook();
		updateFull(level);
	}

	private void craftBook() {
		ItemStack book = getItem(BOOK), ink = getItem(INK), feather = getItem(FEATHER);
		if (!book.is(Items.BOOK) || !ink.is(Items.INK_SAC) || !feather.is(Items.FEATHER)) return;
		book.shrink(1);
		ink.shrink(1);
		feather.shrink(1);
		setItem(WRITING, new ItemStack(Items.WRITABLE_BOOK));
	}

	@Override
	public void onMqttMessage(String topic, String payload) {
		if (isRemoved() || !(level instanceof ServerLevel serverLevel)) return;
		ItemStack book = getItem(WRITING);
		if (!book.is(Items.WRITABLE_BOOK) || isFull(book)) return;

		WritableBookContent content = book.getOrDefault(DataComponents.WRITABLE_BOOK_CONTENT, WritableBookContent.EMPTY);
		List<Filterable<String>> pages = new ArrayList<>(content.pages());
		for (String page : Documents.pages(Messages.textOf(payload), WritableBookContent.MAX_PAGES - pages.size())) {
			pages.add(Filterable.passThrough(page));
		}
		book.set(DataComponents.WRITABLE_BOOK_CONTENT, new WritableBookContent(pages));
		setChanged();
		updateFull(serverLevel);
	}

	private static boolean isFull(ItemStack book) {
		WritableBookContent content = book.get(DataComponents.WRITABLE_BOOK_CONTENT);
		return content != null && content.pages().size() >= WritableBookContent.MAX_PAGES;
	}

	private void updateFull(ServerLevel level) {
		BlockState state = getBlockState();
		if (state.getBlock() instanceof WritingStationBlock block) {
			block.setFull(state, level, worldPosition, isFull(getItem(WRITING)));
		}
	}

	/** Hoppers may only take the book once it is full. */
	@Override
	public boolean canTakeItemThroughFace(int slot, ItemStack stack, Direction direction) {
		return slot == WRITING && isFull(stack);
	}
}
