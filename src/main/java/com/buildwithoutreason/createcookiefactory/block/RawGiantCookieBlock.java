package com.buildwithoutreason.createcookiefactory.block;

import com.mojang.serialization.MapCodec;
import com.simibubi.create.content.kinetics.fan.AirCurrent;
import com.simibubi.create.content.kinetics.fan.EncasedFanBlockEntity;
import com.simibubi.create.content.kinetics.fan.processing.AllFanProcessingTypes;
import com.simibubi.create.content.kinetics.fan.processing.FanProcessingType;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.LevelAccessor;
import net.minecraft.world.level.LevelReader;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.block.state.properties.IntegerProperty;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.VoxelShape;

/** Raw dough that bakes where it lies, once an Encased Fan blows hot air over it. */
public class RawGiantCookieBlock extends Block {
    public static final MapCodec<RawGiantCookieBlock> CODEC = simpleCodec(RawGiantCookieBlock::new);
    public static final int MAX_BAKE = 7;
    public static final IntegerProperty BAKE = IntegerProperty.create("bake", 0, MAX_BAKE);
    private static final int CHECK_INTERVAL = 40;
    private static final int FAN_RANGE = 20;
    private static final VoxelShape SHAPE = Block.box(1, 0, 1, 15, 3, 15);

    public RawGiantCookieBlock(Properties properties) {
        super(properties);
        registerDefaultState(stateDefinition.any().setValue(BAKE, 0));
    }

    @Override
    protected MapCodec<RawGiantCookieBlock> codec() {
        return CODEC;
    }

    @Override
    protected void onPlace(BlockState state, Level level, BlockPos pos, BlockState oldState, boolean moved) {
        level.scheduleTick(pos, this, CHECK_INTERVAL);
    }

    @Override
    protected void tick(BlockState state, ServerLevel level, BlockPos pos, RandomSource random) {
        if (!isInHotAir(level, pos)) {
            level.scheduleTick(pos, this, CHECK_INTERVAL);
            return;
        }
        level.sendParticles(ParticleTypes.SMOKE, pos.getX() + 0.5, pos.getY() + 0.3, pos.getZ() + 0.5, 6, 0.3, 0.05, 0.3, 0.01);
        int bake = state.getValue(BAKE);
        if (bake < MAX_BAKE) {
            level.setBlock(pos, state.setValue(BAKE, bake + 1), Block.UPDATE_CLIENTS);
            level.scheduleTick(pos, this, CHECK_INTERVAL);
        } else {
            level.setBlockAndUpdate(pos, CookieBlocks.GIANT_COOKIE.get().defaultBlockState());
            level.playSound(null, pos, SoundEvents.FIRE_EXTINGUISH, SoundSource.BLOCKS, 0.4F, 1.6F);
        }
    }

    private static boolean isInHotAir(Level level, BlockPos pos) {
        for (Direction wind : Direction.values()) {
            for (int distance = 1; distance <= FAN_RANGE; distance++) {
                BlockPos from = pos.relative(wind, -distance);
                if (!level.isLoaded(from)) {
                    break;
                }
                if (level.getBlockEntity(from) instanceof EncasedFanBlockEntity fan) {
                    if (blowsHot(fan, wind, distance)) {
                        return true;
                    }
                    break;
                }
            }
        }
        return false;
    }

    private static boolean blowsHot(EncasedFanBlockEntity fan, Direction wind, int distance) {
        AirCurrent air = fan.getAirCurrent();
        if (air == null || !air.pushing || fan.getAirFlowDirection() != wind || air.maxDistance < distance - 1) {
            return false;
        }
        FanProcessingType type = air.getTypeAt(Math.min(distance - 0.5F, air.maxDistance));
        return type == AllFanProcessingTypes.SMOKING || type == AllFanProcessingTypes.BLASTING;
    }

    @Override
    protected VoxelShape getShape(BlockState state, BlockGetter level, BlockPos pos, CollisionContext context) {
        return SHAPE;
    }

    @Override
    protected BlockState updateShape(BlockState state, Direction side, BlockState neighbor, LevelAccessor level, BlockPos pos, BlockPos neighborPos) {
        return side == Direction.DOWN && !state.canSurvive(level, pos) ? Blocks.AIR.defaultBlockState() : state;
    }

    @Override
    protected boolean canSurvive(BlockState state, LevelReader level, BlockPos pos) {
        return level.getBlockState(pos.below()).isSolid();
    }

    @Override
    protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> builder) {
        builder.add(BAKE);
    }
}
