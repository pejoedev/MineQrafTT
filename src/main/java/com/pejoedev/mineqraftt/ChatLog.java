package com.pejoedev.mineqraftt;

import net.minecraft.resources.ResourceKey;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;
import org.jspecify.annotations.Nullable;

import java.util.ArrayDeque;
import java.util.Deque;
import java.util.Iterator;

/** Remembers recent chat messages with where they were said, for the Voice Recorder. Server thread only. */
public final class ChatLog {
	private static final int MAX_ENTRIES = 64;

	public record Entry(long seq, String uuid, String name, ResourceKey<Level> dimension, Vec3 pos, String message) {}

	private static final Deque<Entry> ENTRIES = new ArrayDeque<>();
	private static long nextSeq = 1;

	private ChatLog() {}

	public static void add(ServerPlayer player, String message) {
		ENTRIES.addFirst(new Entry(nextSeq++, player.getUUID().toString(), player.getPlainTextName(),
			player.level().dimension(), player.position(), message));
		if (ENTRIES.size() > MAX_ENTRIES) ENTRIES.removeLast();
	}

	/** Newest message said within {@code range} blocks of {@code center} that is newer than {@code afterSeq}. */
	public static @Nullable Entry latestNear(ResourceKey<Level> dimension, Vec3 center, double range, long afterSeq) {
		for (Iterator<Entry> it = ENTRIES.iterator(); it.hasNext(); ) {
			Entry entry = it.next();
			if (entry.seq() <= afterSeq) return null; // the rest is older
			if (entry.dimension() == dimension && entry.pos().distanceToSqr(center) <= range * range) return entry;
		}
		return null;
	}

	public static void clear() {
		ENTRIES.clear();
	}
}
