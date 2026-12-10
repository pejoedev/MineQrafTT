package com.pejoedev.mineqraftt.machine;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.block.state.properties.BooleanProperty;

/**
 * While its book is not full, it gives redstone level 1 downwards, which locks a hopper underneath.
 * Once the book is full it stops that, so the hopper can take the book, and powers its four sides instead.
 */
public class WritingStationBlock extends MachineBlock {
	public static final BooleanProperty FULL = BooleanProperty.create("full");
	public static final int SIDE_POWER = 15;

	public WritingStationBlock(Properties properties, Machine machine) {
		super(properties, machine);
		registerDefaultState(defaultBlockState().setValue(FULL, false));
	}

	@Override
	protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> builder) {
		super.createBlockStateDefinition(builder);
		builder.add(FULL);
	}

	public void setFull(BlockState state, ServerLevel level, BlockPos pos, boolean full) {
		if (state.getValue(FULL) == full) return;
		level.setBlock(pos, state.setValue(FULL, full), Block.UPDATE_ALL);
		level.updateNeighborsAt(pos, this, null);
	}

	@Override
	protected boolean isSignalSource(BlockState state) {
		return true;
	}

	/** {@code direction} points from the block asking towards this one: UP means the block below is asking. */
	@Override
	protected int getSignal(BlockState state, BlockGetter level, BlockPos pos, Direction direction) {
		if (state.getValue(FULL)) {
			return direction.getAxis().isHorizontal() ? SIDE_POWER : 0;
		}
		return direction == Direction.UP ? 1 : 0;
	}
}
