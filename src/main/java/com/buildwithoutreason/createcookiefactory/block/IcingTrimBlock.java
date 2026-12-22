package com.buildwithoutreason.createcookiefactory.block;

import com.mojang.serialization.MapCodec;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.item.context.BlockPlaceContext;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.LevelAccessor;
import net.minecraft.world.level.LevelReader;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.block.state.properties.BooleanProperty;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.VoxelShape;

/** Icing that drips down the side of a block. On the low side of stairs or slabs it hangs lower, for roofs. */
public class IcingTrimBlock extends WallMountedBlock {
    public static final MapCodec<IcingTrimBlock> CODEC = simpleCodec(IcingTrimBlock::new);
    public static final BooleanProperty LOW = BooleanProperty.create("low");

    public IcingTrimBlock(Properties properties) {
        super(properties, 0, 7, 16, 16, 1);
        registerDefaultState(defaultBlockState().setValue(LOW, false));
    }

    @Override
    protected MapCodec<IcingTrimBlock> codec() {
        return CODEC;
    }

    @Override
    protected boolean holds(LevelReader level, BlockPos wall, Direction side) {
        return top(level, wall, side) > 0;
    }

    /** How high the wall reaches where the icing touches it. A face shape's own bounds are those of the whole block. */
    private static double top(LevelReader level, BlockPos wall, Direction side) {
        return level.getBlockState(wall).getCollisionShape(level, wall).getFaceShape(side).toAabbs().stream()
                .mapToDouble(box -> box.maxY).max().orElse(0);
    }

    private static BlockState fit(BlockState state, LevelReader level, BlockPos pos) {
        Direction facing = state.getValue(FACING);
        return state.setValue(LOW, top(level, pos.relative(facing.getOpposite()), facing) <= 0.5);
    }

    @Override
    public BlockState getStateForPlacement(BlockPlaceContext context) {
        BlockState state = super.getStateForPlacement(context);
        return state == null ? null : fit(state, context.getLevel(), context.getClickedPos());
    }

    @Override
    protected BlockState updateShape(BlockState state, Direction side, BlockState neighbor, LevelAccessor level, BlockPos pos, BlockPos neighborPos) {
        BlockState next = super.updateShape(state, side, neighbor, level, pos, neighborPos);
        return next.is(this) ? fit(next, level, pos) : next;
    }

    @Override
    protected VoxelShape getShape(BlockState state, BlockGetter level, BlockPos pos, CollisionContext context) {
        VoxelShape shape = super.getShape(state, level, pos, context);
        return state.getValue(LOW) ? shape.move(0, -0.5, 0) : shape;
    }

    @Override
    protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> builder) {
        super.createBlockStateDefinition(builder);
        builder.add(LOW);
    }
}
