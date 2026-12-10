package com.pejoedev.mineqraftt.machine.entity;

import com.pejoedev.mineqraftt.ChatLog;
import com.pejoedev.mineqraftt.item.ModComponents;
import com.pejoedev.mineqraftt.item.ModItems;
import com.pejoedev.mineqraftt.item.SubtitleData;
import com.pejoedev.mineqraftt.machine.Machine;
import com.pejoedev.mineqraftt.machine.MachineBlockEntity;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.Vec3;

/**
 * On a rising redstone edge, turns one Paper (or blank Subtitle) into a Subtitle of the newest chat message said within
 * {@link #RANGE} blocks that it has not recorded yet.
 */
public class VoiceRecorderBlockEntity extends MachineBlockEntity {
	public static final int STATUS_RECORDED = 1, STATUS_NOTHING_HEARD = 2;
	public static final int STATUS_COUNT = 3;
	public static final double RANGE = 16;
	private static final int PAPER = 0, OUTPUT = 1;

	private long lastRecordedSeq;

	public VoiceRecorderBlockEntity(BlockPos pos, BlockState state) {
		super(Machine.VOICE_RECORDER, pos, state);
	}

	@Override
	public void onRedstone(ServerLevel level, int power, boolean wasPowered) {
		if (!isRisingEdge(power, wasPowered)) return;
		ItemStack paper = getItem(PAPER);
		if (!machine.layout().kind(PAPER).accepts(paper) || !getItem(OUTPUT).isEmpty()) return;

		ChatLog.Entry entry = ChatLog.latestNear(level.dimension(), Vec3.atCenterOf(worldPosition), RANGE, lastRecordedSeq);
		if (entry == null) {
			setStatus(STATUS_NOTHING_HEARD);
			return;
		}

		ItemStack subtitle = new ItemStack(ModItems.SUBTITLE);
		subtitle.set(ModComponents.SUBTITLE, new SubtitleData(entry.uuid(), entry.name(),
			level.getServer().getWorldData().getLevelName(), entry.dimension().identifier().toString(), entry.message()));
		setItem(OUTPUT, subtitle);
		paper.shrink(1);
		lastRecordedSeq = entry.seq();
		setStatus(STATUS_RECORDED);
	}
}
