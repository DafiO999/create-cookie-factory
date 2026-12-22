package com.buildwithoutreason.createcookiefactory.block;

import com.google.common.collect.Maps;
import java.util.Map;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.item.context.BlockPlaceContext;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.LevelAccessor;
import net.minecraft.world.level.LevelReader;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.HorizontalDirectionalBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.VoxelShape;

/** A flat block that hangs on the side of another and faces away from it. */
public abstract class WallMountedBlock extends HorizontalDirectionalBlock {
    private final Map<Direction, VoxelShape> shapes;

    /** @param x0 left edge when facing south, in pixels; the other bounds follow */
    protected WallMountedBlock(Properties properties, double x0, double y0, double x1, double y1, double depth) {
        super(properties);
        shapes = Maps.immutableEnumMap(Map.of(
                Direction.SOUTH, box(x0, y0, 0, x1, y1, depth), Direction.NORTH, box(16 - x1, y0, 16 - depth, 16 - x0, y1, 16),
                Direction.EAST, box(0, y0, 16 - x1, depth, y1, 16 - x0), Direction.WEST, box(16 - depth, y0, x0, 16, y1, x1)));
        registerDefaultState(stateDefinition.any().setValue(FACING, Direction.NORTH));
    }

    protected boolean holds(LevelReader level, BlockPos wall, Direction side) {
        return level.getBlockState(wall).isFaceSturdy(level, wall, side);
    }

    @Override
    protected boolean canSurvive(BlockState state, LevelReader level, BlockPos pos) {
        Direction facing = state.getValue(FACING);
        return holds(level, pos.relative(facing.getOpposite()), facing);
    }

    @Override
    public BlockState getStateForPlacement(BlockPlaceContext context) {
        for (Direction look : context.getNearestLookingDirections()) {
            if (look.getAxis().isHorizontal()) {
                BlockState state = defaultBlockState().setValue(FACING, look.getOpposite());
                if (state.canSurvive(context.getLevel(), context.getClickedPos())) {
                    return state;
                }
            }
        }
        return null;
    }

    @Override
    protected BlockState updateShape(BlockState state, Direction side, BlockState neighbor, LevelAccessor level, BlockPos pos, BlockPos neighborPos) {
        return side == state.getValue(FACING).getOpposite() && !state.canSurvive(level, pos) ? Blocks.AIR.defaultBlockState() : state;
    }

    @Override
    protected VoxelShape getShape(BlockState state, BlockGetter level, BlockPos pos, CollisionContext context) {
        return shapes.get(state.getValue(FACING));
    }

    @Override
    protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> builder) {
        builder.add(FACING);
    }
}
