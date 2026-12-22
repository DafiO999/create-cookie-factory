package com.buildwithoutreason.createcookiefactory.block;

import com.mojang.serialization.MapCodec;
import net.minecraft.core.BlockPos;
import net.minecraft.core.component.DataComponents;
import net.minecraft.network.chat.Component;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.ItemInteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.EntityBlock;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.BlockHitResult;

/** Honors one cookie. A named tag or paper changes what its plaque says. */
public class CookieFrameBlock extends WallMountedBlock implements EntityBlock {
    public static final MapCodec<CookieFrameBlock> CODEC = simpleCodec(CookieFrameBlock::new);

    public CookieFrameBlock(Properties properties) {
        super(properties, 1, 0, 15, 16, 2);
    }

    @Override
    protected MapCodec<CookieFrameBlock> codec() {
        return CODEC;
    }

    @Override
    public BlockEntity newBlockEntity(BlockPos pos, BlockState state) {
        return new CookieFrameBlockEntity(pos, state);
    }

    @Override
    protected ItemInteractionResult useItemOn(ItemStack stack, BlockState state, Level level, BlockPos pos, Player player,
            InteractionHand hand, BlockHitResult hit) {
        Component words = stack.is(Items.NAME_TAG) || stack.is(Items.PAPER) ? stack.get(DataComponents.CUSTOM_NAME) : null;
        if (words != null && level.getBlockEntity(pos) instanceof CookieFrameBlockEntity frame) {
            if (!level.isClientSide) {
                frame.setTitle(words);
                level.playSound(null, pos, SoundEvents.VILLAGER_WORK_CARTOGRAPHER, SoundSource.BLOCKS, 1, 1);
            }
            return ItemInteractionResult.sidedSuccess(level.isClientSide);
        }
        return CookieHolderBlock.put(stack, level, pos, player);
    }

    @Override
    protected InteractionResult useWithoutItem(BlockState state, Level level, BlockPos pos, Player player, BlockHitResult hit) {
        return CookieHolderBlock.take(level, pos, player, 1);
    }

    @Override
    protected void onRemove(BlockState state, Level level, BlockPos pos, BlockState newState, boolean moved) {
        if (!moved) {
            CookieHolderBlock.drop(state, level, pos, newState);
        }
        super.onRemove(state, level, pos, newState, moved);
    }

    @Override
    protected boolean hasAnalogOutputSignal(BlockState state) {
        return true;
    }

    @Override
    protected int getAnalogOutputSignal(BlockState state, Level level, BlockPos pos) {
        return level.getBlockEntity(pos) instanceof CookieHolderBlockEntity frame && !frame.cookies().isEmpty() ? 15 : 0;
    }
}
