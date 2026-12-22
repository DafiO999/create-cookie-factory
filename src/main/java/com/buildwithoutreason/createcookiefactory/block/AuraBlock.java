package com.buildwithoutreason.createcookiefactory.block;

import java.util.List;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Holder;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.util.RandomSource;
import net.minecraft.world.effect.MobEffect;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.block.AirBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.AABB;

/** Air that does something around a player with an effect, and fades once the player has moved on. */
public abstract class AuraBlock extends AirBlock {
    private static final int FADE_TICKS = 4;

    private final Holder<MobEffect> effect;

    protected AuraBlock(Properties properties, Holder<MobEffect> effect) {
        super(properties);
        this.effect = effect;
    }

    /** In the first of the player's two blocks that has room. Another aura counts as taken. */
    void follow(ServerLevel level, Player player, List<BlockPos> spots) {
        if (!player.hasEffect(effect)) {
            return;
        }
        for (BlockPos pos : spots) {
            BlockState state = level.getBlockState(pos);
            if (state.is(this)) {
                return;
            }
            if (state.isAir() && !(state.getBlock() instanceof AuraBlock)) {
                level.setBlockAndUpdate(pos, defaultBlockState());
                level.scheduleTick(pos, this, FADE_TICKS);
                return;
            }
        }
    }

    /** Surrounds a player with the aura of each effect they have. */
    public static void surround(ServerLevel level, Player player) {
        BlockPos feet = player.blockPosition();
        CookieBlocks.REDSTONE_AURA.get().follow(level, player, List.of(feet, feet.above()));
        CookieBlocks.LIGHT_AURA.get().follow(level, player, List.of(feet.above(), feet));
    }

    @Override
    protected void tick(BlockState state, ServerLevel level, BlockPos pos, RandomSource random) {
        if (level.getEntitiesOfClass(Player.class, new AABB(pos), player -> player.hasEffect(effect)).isEmpty()) {
            level.removeBlock(pos, false);
        } else {
            level.scheduleTick(pos, this, FADE_TICKS);
        }
    }
}
