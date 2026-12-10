package com.pejoedev.mineqraftt.machine;

import com.pejoedev.mineqraftt.machine.entity.ReceiverBlockEntity;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.level.block.state.properties.IntegerProperty;
import net.minecraft.world.level.redstone.Orientation;
import org.jspecify.annotations.Nullable;

/** Outputs the redstone level its block entity received, or a short observer-like pulse for messages without a level. */
public class ReceiverBlock extends MachineBlock {
	public static final IntegerProperty POWER = BlockStateProperties.POWER;
	public static final int PULSE_TICKS = 2;

	public ReceiverBlock(Properties properties, Machine machine) {
		super(properties, machine);
		registerDefaultState(defaultBlockState().setValue(POWER, 0));
	}

	@Override
	protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> builder) {
		super.createBlockStateDefinition(builder);
		builder.add(POWER);
	}

	/** Full-strength pulse, after which the output goes back to the held level. */
	public void pulse(BlockState state, ServerLevel level, BlockPos pos) {
		setOutput(state, level, pos, 15);
		level.scheduleTick(pos, this, PULSE_TICKS);
	}

	public void setOutput(BlockState state, ServerLevel level, BlockPos pos, int power) {
		if (state.getValue(POWER) == power) return;
		level.setBlock(pos, state.setValue(POWER, power), Block.UPDATE_ALL);
		level.updateNeighborsAt(pos, this, null);
	}

	@Override
	protected void tick(BlockState state, ServerLevel level, BlockPos pos, RandomSource random) {
		// End of a pulse: back to whatever the last "power" message set.
		int held = level.getBlockEntity(pos) instanceof ReceiverBlockEntity be ? be.heldPower() : 0;
		setOutput(state, level, pos, held);
	}

	@Override
	protected void neighborChanged(BlockState state, Level level, BlockPos pos, Block block, @Nullable Orientation orientation, boolean movedByPiston) {
		// A receiver only outputs; it ignores incoming redstone (which would include its own signal).
	}

	@Override
	protected boolean isSignalSource(BlockState state) {
		return true;
	}

	@Override
	protected int getSignal(BlockState state, BlockGetter level, BlockPos pos, Direction direction) {
		return state.getValue(POWER);
	}
}
