package com.pejoedev.mineqraftt.client;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.math.Axis;
import com.pejoedev.mineqraftt.machine.entity.BulletinBoardBlockEntity;
import net.minecraft.client.gui.Font;
import net.minecraft.client.renderer.SubmitNodeCollector;
import net.minecraft.client.renderer.blockentity.BlockEntityRenderer;
import net.minecraft.client.renderer.blockentity.BlockEntityRendererProvider;
import net.minecraft.client.renderer.blockentity.state.BlockEntityRenderState;
import net.minecraft.client.renderer.feature.ModelFeatureRenderer;
import net.minecraft.client.renderer.state.level.CameraRenderState;
import net.minecraft.network.chat.Component;
import net.minecraft.util.FormattedCharSequence;
import net.minecraft.world.phys.Vec3;
import org.jspecify.annotations.Nullable;

import java.util.List;

/** Draws the Bulletin Board's text on all four sides, glowing, above the light strip. */
public class BulletinBoardRenderer implements BlockEntityRenderer<BulletinBoardBlockEntity, BulletinBoardRenderer.State> {
	private static final float SCALE = 1 / 80f;
	private static final int LINE_WIDTH = 64;
	private static final int LINE_HEIGHT = 9;
	private static final int MAX_LINES = 5;
	private static final float TOP = 0.40f; // first line, relative to the block centre
	private static final int TEXT_COLOR = 0xFFFFFFFF;
	private static final int FULL_BRIGHT = 0xF000F0;

	public static class State extends BlockEntityRenderState {
		public String text = "";
	}

	private final Font font;

	public BulletinBoardRenderer(BlockEntityRendererProvider.Context context) {
		this.font = context.font();
	}

	@Override
	public State createRenderState() {
		return new State();
	}

	@Override
	public void extractRenderState(BulletinBoardBlockEntity board, State state, float partialTicks, Vec3 cameraPosition,
			ModelFeatureRenderer.@Nullable CrumblingOverlay breakProgress) {
		BlockEntityRenderer.super.extractRenderState(board, state, partialTicks, cameraPosition, breakProgress);
		state.text = board.text();
	}

	@Override
	public void submit(State state, PoseStack poseStack, SubmitNodeCollector collector, CameraRenderState camera) {
		if (state.text.isEmpty()) return;
		List<FormattedCharSequence> lines = font.split(Component.literal(state.text), LINE_WIDTH);
		int count = Math.min(lines.size(), MAX_LINES);

		for (int side = 0; side < 4; side++) {
			poseStack.pushPose();
			poseStack.translate(0.5f, 0.5f, 0.5f);
			poseStack.rotateDegrees(Axis.YP, 90f * side);
			poseStack.translate(0f, TOP, 0.501f);
			poseStack.scale(SCALE, -SCALE, SCALE);
			for (int i = 0; i < count; i++) {
				FormattedCharSequence line = lines.get(i);
				collector.submitText(poseStack, -font.width(line) / 2f, i * LINE_HEIGHT, line, false,
					Font.DisplayMode.POLYGON_OFFSET, FULL_BRIGHT, TEXT_COLOR, 0, 0);
			}
			poseStack.popPose();
		}
	}
}
