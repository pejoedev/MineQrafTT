package com.pejoedev.mineqraftt.machine;

import com.pejoedev.mineqraftt.machine.entity.SignerBlockEntity;
import com.pejoedev.mineqraftt.mqtt.MqttManager;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.context.BlockPlaceContext;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.BaseEntityBlock;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.entity.BlockEntityTicker;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.level.block.state.properties.BooleanProperty;
import net.minecraft.world.level.redstone.Orientation;
import net.minecraft.world.phys.BlockHitResult;
import org.jspecify.annotations.Nullable;

/** Block for all machines: opens the GUI, ticks the block entity and passes redstone changes to it. */
public class MachineBlock extends BaseEntityBlock {
	/** Whether the block is receiving redstone power. Used to detect rising edges. */
	public static final BooleanProperty POWERED = BlockStateProperties.POWERED;
	/** False while a networked machine has no MQTT connection: its side lights blink. Always true for local machines. */
	public static final BooleanProperty ONLINE = BooleanProperty.create("online");

	protected final Machine machine;

	public MachineBlock(Properties properties, Machine machine) {
		super(properties);
		this.machine = machine;
		registerDefaultState(stateDefinition.any().setValue(POWERED, false).setValue(ONLINE, true));
	}

	@Override
	protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> builder) {
		builder.add(POWERED, ONLINE);
	}

	@Override
	protected boolean hasAnalogOutputSignal(BlockState state) {
		return machine.hasComparatorOutput();
	}

	@Override
	protected int getAnalogOutputSignal(BlockState state, Level level, BlockPos pos, Direction direction) {
		return level.getBlockEntity(pos) instanceof MachineBlockEntity be ? be.comparatorSignal() : 0;
	}

	@Override
	public BlockState getStateForPlacement(BlockPlaceContext context) {
		// Being placed next to a power source does not count as a rising edge.
		return defaultBlockState()
			.setValue(POWERED, context.getLevel().hasNeighborSignal(context.getClickedPos()))
			.setValue(ONLINE, !machine.networked() || MqttManager.isConnected());
	}

	@Override
	public BlockEntity newBlockEntity(BlockPos pos, BlockState state) {
		return machine.createBlockEntity(pos, state);
	}

	@Override
	public <T extends BlockEntity> @Nullable BlockEntityTicker<T> getTicker(Level level, BlockState state, BlockEntityType<T> type) {
		if (level.isClientSide()) return null;
		return (tickLevel, pos, tickState, be) -> {
			if (be instanceof MachineBlockEntity machineEntity) machineEntity.baseTick((ServerLevel) tickLevel);
		};
	}

	@Override
	protected InteractionResult useWithoutItem(BlockState state, Level level, BlockPos pos, Player player, BlockHitResult hitResult) {
		if (!level.isClientSide() && level.getBlockEntity(pos) instanceof MachineBlockEntity be) {
			player.openMenu(be);
		}
		return InteractionResult.SUCCESS;
	}

	@Override
	public void setPlacedBy(Level level, BlockPos pos, BlockState state, @Nullable LivingEntity by, ItemStack itemStack) {
		super.setPlacedBy(level, pos, state, by, itemStack);
		if (by instanceof Player player && level.getBlockEntity(pos) instanceof SignerBlockEntity signer) {
			signer.setOwner(player);
		}
	}

	@Override
	protected void neighborChanged(BlockState state, Level level, BlockPos pos, Block block, @Nullable Orientation orientation, boolean movedByPiston) {
		if (!(level instanceof ServerLevel serverLevel)) return;
		int power = level.getBestNeighborSignal(pos);
		boolean wasPowered = state.getValue(POWERED);
		if (level.getBlockEntity(pos) instanceof MachineBlockEntity be) {
			be.onRedstone(serverLevel, power, wasPowered);
		}
		if ((power > 0) != wasPowered && level.getBlockState(pos).is(this)) {
			level.setBlock(pos, level.getBlockState(pos).setValue(POWERED, power > 0), Block.UPDATE_CLIENTS);
		}
	}
}
