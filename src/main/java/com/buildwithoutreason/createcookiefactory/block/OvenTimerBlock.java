package com.buildwithoutreason.createcookiefactory.block;

import com.buildwithoutreason.createcookiefactory.CookieSounds;
import com.mojang.serialization.MapCodec;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.context.BlockPlaceContext;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.EntityBlock;
import net.minecraft.world.level.block.HorizontalDirectionalBlock;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.entity.BlockEntityTicker;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.level.block.state.properties.BooleanProperty;
import net.minecraft.world.level.block.state.properties.IntegerProperty;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.VoxelShape;

/** Wind it up, and it gives a redstone pulse and a very loud ding when the time is up. */
public class OvenTimerBlock extends HorizontalDirectionalBlock implements EntityBlock {
    public static final MapCodec<OvenTimerBlock> CODEC = simpleCodec(OvenTimerBlock::new);
    public static final int MAX_DIAL = 12;
    /** Steps of five seconds left. */
    public static final IntegerProperty DIAL = IntegerProperty.create("dial", 0, MAX_DIAL);
    public static final BooleanProperty POWERED = BlockStateProperties.POWERED;
    private static final VoxelShape ALONG_X = box(3, 0, 4, 13, 12, 12);
    private static final VoxelShape ALONG_Z = box(4, 0, 3, 12, 12, 13);

    public OvenTimerBlock(Properties properties) {
        super(properties);
        registerDefaultState(stateDefinition.any().setValue(FACING, Direction.NORTH).setValue(DIAL, 0).setValue(POWERED, false));
    }

    @Override
    protected MapCodec<OvenTimerBlock> codec() {
        return CODEC;
    }

    @Override
    public BlockEntity newBlockEntity(BlockPos pos, BlockState state) {
        return new OvenTimerBlockEntity(pos, state);
    }

    @Override
    @SuppressWarnings("unchecked")
    public <T extends BlockEntity> BlockEntityTicker<T> getTicker(Level level, BlockState state, BlockEntityType<T> type) {
        return level.isClientSide || type != CookieBlocks.OVEN_TIMER_ENTITY.get() ? null
                : (BlockEntityTicker<T>) (BlockEntityTicker<OvenTimerBlockEntity>) OvenTimerBlockEntity::tick;
    }

    @Override
    protected InteractionResult useWithoutItem(BlockState state, Level level, BlockPos pos, Player player, BlockHitResult hit) {
        if (!level.isClientSide && level.getBlockEntity(pos) instanceof OvenTimerBlockEntity timer) {
            boolean back = player.isSecondaryUseActive();
            if (back) {
                timer.reset();
            } else {
                timer.wind();
            }
            level.playSound(null, pos, CookieSounds.WIND.get(), SoundSource.BLOCKS, 0.6F, back ? 0.7F : 0.9F + state.getValue(DIAL) * 0.05F);
        }
        return InteractionResult.sidedSuccess(level.isClientSide);
    }

    static void power(Level level, BlockPos pos, boolean powered) {
        BlockState state = level.getBlockState(pos).setValue(POWERED, powered);
        level.setBlockAndUpdate(pos, state);
        level.updateNeighborsAt(pos.below(), state.getBlock());
    }

    @Override
    protected void onRemove(BlockState state, Level level, BlockPos pos, BlockState newState, boolean moved) {
        if (!moved && state.getValue(POWERED) && !state.is(newState.getBlock())) {
            level.updateNeighborsAt(pos.below(), this);
        }
        super.onRemove(state, level, pos, newState, moved);
    }

    @Override
    protected boolean isSignalSource(BlockState state) {
        return true;
    }

    @Override
    protected int getSignal(BlockState state, BlockGetter level, BlockPos pos, Direction side) {
        return state.getValue(POWERED) ? 15 : 0;
    }

    @Override
    protected int getDirectSignal(BlockState state, BlockGetter level, BlockPos pos, Direction side) {
        return side == Direction.UP ? getSignal(state, level, pos, side) : 0;
    }

    @Override
    protected boolean hasAnalogOutputSignal(BlockState state) {
        return true;
    }

    @Override
    protected int getAnalogOutputSignal(BlockState state, Level level, BlockPos pos) {
        return state.getValue(DIAL);
    }

    @Override
    public BlockState getStateForPlacement(BlockPlaceContext context) {
        return defaultBlockState().setValue(FACING, context.getHorizontalDirection().getOpposite());
    }

    @Override
    protected VoxelShape getShape(BlockState state, BlockGetter level, BlockPos pos, CollisionContext context) {
        return state.getValue(FACING).getAxis() == Direction.Axis.Z ? ALONG_X : ALONG_Z;
    }

    @Override
    protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> builder) {
        builder.add(FACING, DIAL, POWERED);
    }
}
