package com.pejoedev.mineqraftt.machine;

import org.jspecify.annotations.Nullable;

import java.util.List;

/**
 * Slots of a machine and where they are drawn. Shared by server and client, so menus match on both sides.
 * {@code statuses} are the status texts the GUI can show (index 0 = no status).
 */
public record MachineLayout(List<SlotSpec> slots, int statuses) {
	/** One slot: position in the GUI, what it accepts, and an optional label key under "slot.mineqraftt.". */
	public record SlotSpec(int x, int y, SlotKind kind, @Nullable String label) {}

	public static final int ROW_Y = 32;

	public int size() {
		return slots.size();
	}

	public SlotKind kind(int slot) {
		return slots.get(slot).kind();
	}

	/** The first slot holding a note, or -1. Its address is shown in the GUI. */
	public int noteSlot() {
		for (int i = 0; i < slots.size(); i++) {
			SlotKind kind = slots.get(i).kind();
			if (kind == SlotKind.POSTAL_NOTE || kind == SlotKind.ANY_NOTE) return i;
		}
		return -1;
	}

	static SlotSpec slot(int x, SlotKind kind, @Nullable String label) {
		return new SlotSpec(x, ROW_Y, kind, label);
	}
}
