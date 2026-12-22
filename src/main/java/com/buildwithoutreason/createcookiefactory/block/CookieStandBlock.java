package com.buildwithoutreason.createcookiefactory.block;

import com.mojang.serialization.MapCodec;
import net.minecraft.core.BlockPos;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.shapes.Shapes;

/** One cookie under a glass dome, slowly turning. */
public class CookieStandBlock extends CookieHolderBlock {
    public static final MapCodec<CookieStandBlock> CODEC = simpleCodec(CookieStandBlock::new);

    public CookieStandBlock(Properties properties) {
        super(properties, Shapes.or(box(4, 0, 4, 12, 4, 12), box(1, 4, 1, 15, 5, 15), box(2, 5, 2, 14, 12, 14), box(4, 12, 4, 12, 15, 12)));
    }

    @Override
    protected MapCodec<CookieStandBlock> codec() {
        return CODEC;
    }

    @Override
    public BlockEntity newBlockEntity(BlockPos pos, BlockState state) {
        return CookieHolderBlockEntity.stand(pos, state);
    }

    @Override
    protected InteractionResult useWithoutItem(BlockState state, Level level, BlockPos pos, Player player, BlockHitResult hit) {
        return take(level, pos, player, 1);
    }
}
