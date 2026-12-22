package com.buildwithoutreason.createcookiefactory.block;

import com.buildwithoutreason.createcookiefactory.CookieSounds;
import com.buildwithoutreason.createcookiefactory.Villagers;
import com.mojang.serialization.MapCodec;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.ItemInteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.shapes.Shapes;

/** Nobody has ever taken a cookie from it without being heard. */
public class CookieJarBlock extends CookieHolderBlock {
    public static final MapCodec<CookieJarBlock> CODEC = simpleCodec(CookieJarBlock::new);

    public CookieJarBlock(Properties properties) {
        super(properties, Shapes.or(box(2, 0, 2, 14, 12, 14), box(3, 12, 3, 13, 14, 13), box(6, 14, 6, 10, 16, 10)));
    }

    @Override
    protected MapCodec<CookieJarBlock> codec() {
        return CODEC;
    }

    @Override
    public BlockEntity newBlockEntity(BlockPos pos, BlockState state) {
        return CookieHolderBlockEntity.jar(pos, state);
    }

    @Override
    protected ItemInteractionResult useItemOn(ItemStack stack, BlockState state, Level level, BlockPos pos, Player player,
            InteractionHand hand, BlockHitResult hit) {
        ItemInteractionResult result = super.useItemOn(stack, state, level, pos, player, hand, hit);
        if (result.consumesAction()) {
            clink(level, pos, 0.4F);
        }
        return result;
    }

    /** One cookie, or a whole stack while sneaking. */
    @Override
    protected InteractionResult useWithoutItem(BlockState state, Level level, BlockPos pos, Player player, BlockHitResult hit) {
        InteractionResult result = take(level, pos, player, player.isSecondaryUseActive() ? Item.DEFAULT_MAX_STACK_SIZE : 1);
        if (result.consumesAction()) {
            clink(level, pos, 2);
            if (level instanceof ServerLevel serverLevel) {
                Villagers.stareAt(serverLevel, player);
            }
        }
        return result;
    }

    private static void clink(Level level, BlockPos pos, float volume) {
        if (!level.isClientSide) {
            level.playSound(null, pos, CookieSounds.CLINK.get(), SoundSource.BLOCKS, volume, 0.9F + level.random.nextFloat() * 0.2F);
        }
    }
}
