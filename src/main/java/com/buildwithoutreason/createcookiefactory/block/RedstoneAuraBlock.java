package com.buildwithoutreason.createcookiefactory.block;

import com.buildwithoutreason.createcookiefactory.effect.CookieMobEffects;
import com.mojang.serialization.MapCodec;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.block.AirBlock;
import net.minecraft.world.level.block.state.BlockState;

/** Carries a redstone signal around a charged player. */
public class RedstoneAuraBlock extends AuraBlock {
    public static final MapCodec<AirBlock> CODEC = simpleCodec(RedstoneAuraBlock::new);

    public RedstoneAuraBlock(Properties properties) {
        super(properties, CookieMobEffects.CHARGED);
    }

    @Override
    public MapCodec<AirBlock> codec() {
        return CODEC;
    }

    @Override
    protected boolean isSignalSource(BlockState state) {
        return true;
    }

    @Override
    protected int getSignal(BlockState state, BlockGetter level, BlockPos pos, Direction side) {
        return 15;
    }
}
