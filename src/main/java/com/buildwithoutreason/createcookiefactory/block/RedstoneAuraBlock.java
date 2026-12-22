package com.buildwithoutreason.createcookiefactory.block;

import com.buildwithoutreason.createcookiefactory.effect.CookieMobEffects;
import com.mojang.serialization.MapCodec;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.util.RandomSource;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.block.AirBlock;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.AABB;

/** Air that carries a redstone signal around a charged player, and fades once the player has moved on. */
public class RedstoneAuraBlock extends AirBlock {
    public static final MapCodec<AirBlock> CODEC = simpleCodec(RedstoneAuraBlock::new);
    private static final int FADE_TICKS = 4;

    public RedstoneAuraBlock(Properties properties) {
        super(properties);
    }

    @Override
    public MapCodec<AirBlock> codec() {
        return CODEC;
    }

    /** At the feet, or at the head when something like redstone dust is in the way. */
    public static void placeAt(ServerLevel level, Player player) {
        BlockPos feet = player.blockPosition();
        for (BlockPos pos : new BlockPos[] {feet, feet.above()}) {
            BlockState state = level.getBlockState(pos);
            if (state.is(CookieBlocks.REDSTONE_AURA)) {
                return;
            }
            if (state.isAir()) {
                level.setBlockAndUpdate(pos, CookieBlocks.REDSTONE_AURA.get().defaultBlockState());
                level.scheduleTick(pos, CookieBlocks.REDSTONE_AURA.get(), FADE_TICKS);
                return;
            }
        }
    }

    @Override
    protected void tick(BlockState state, ServerLevel level, BlockPos pos, RandomSource random) {
        if (level.getEntitiesOfClass(Player.class, new AABB(pos), player -> player.hasEffect(CookieMobEffects.CHARGED)).isEmpty()) {
            level.removeBlock(pos, false);
        } else {
            level.scheduleTick(pos, this, FADE_TICKS);
        }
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
