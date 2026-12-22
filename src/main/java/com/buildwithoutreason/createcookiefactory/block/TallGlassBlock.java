package com.buildwithoutreason.createcookiefactory.block;

import com.buildwithoutreason.createcookiefactory.CookieSounds;
import com.buildwithoutreason.createcookiefactory.item.CookieItems;
import com.buildwithoutreason.createcookiefactory.item.CookieMilkItem;
import com.mojang.serialization.MapCodec;
import net.minecraft.core.BlockPos;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.ItemInteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.LevelReader;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.entity.BlockEntityTicker;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.block.state.properties.IntegerProperty;
import net.minecraft.world.phys.BlockHitResult;

/** Four sips of cookie milk, or four dunked cookies. */
public class TallGlassBlock extends CookieHolderBlock {
    public static final MapCodec<TallGlassBlock> CODEC = simpleCodec(TallGlassBlock::new);
    public static final int FULL = 4;
    public static final IntegerProperty LEVEL = IntegerProperty.create("level", 0, FULL);

    public TallGlassBlock(Properties properties) {
        super(properties, box(5, 0, 5, 11, 11, 11));
        registerDefaultState(stateDefinition.any().setValue(LEVEL, 0));
    }

    @Override
    protected MapCodec<TallGlassBlock> codec() {
        return CODEC;
    }

    @Override
    public BlockEntity newBlockEntity(BlockPos pos, BlockState state) {
        return new TallGlassBlockEntity(pos, state);
    }

    @Override
    @SuppressWarnings("unchecked")
    public <T extends BlockEntity> BlockEntityTicker<T> getTicker(Level level, BlockState state, BlockEntityType<T> type) {
        return level.isClientSide || type != CookieBlocks.TALL_GLASS_ENTITY.get() ? null
                : (BlockEntityTicker<T>) (BlockEntityTicker<TallGlassBlockEntity>) TallGlassBlockEntity::tick;
    }

    @Override
    protected ItemInteractionResult useItemOn(ItemStack stack, BlockState state, Level level, BlockPos pos, Player player,
            InteractionHand hand, BlockHitResult hit) {
        ItemInteractionResult result = super.useItemOn(stack, state, level, pos, player, hand, hit);
        if (result.consumesAction() && !level.isClientSide) {
            level.playSound(null, pos, CookieSounds.DUNK.get(), SoundSource.BLOCKS, 0.6F, 1);
        }
        return result;
    }

    /** Takes the cookie out, or a sip if there is none. */
    @Override
    protected InteractionResult useWithoutItem(BlockState state, Level level, BlockPos pos, Player player, BlockHitResult hit) {
        if (!(level.getBlockEntity(pos) instanceof TallGlassBlockEntity glass)) {
            return InteractionResult.PASS;
        }
        boolean used = glass.isDunked();
        if (glass.cookies().isEmpty()) {
            if (state.getValue(LEVEL) == 0) {
                return InteractionResult.PASS;
            }
            used = true;
            if (!level.isClientSide) {
                CookieMilkItem.sip(player, 1);
                level.playSound(null, pos, SoundEvents.GENERIC_DRINK, SoundSource.PLAYERS, 0.6F, 1);
            }
        } else {
            take(level, pos, player, 1);
        }
        if (used && !level.isClientSide) {
            level.setBlockAndUpdate(pos, state.setValue(LEVEL, state.getValue(LEVEL) - 1));
        }
        return InteractionResult.sidedSuccess(level.isClientSide);
    }

    @Override
    public ItemStack getCloneItemStack(LevelReader level, BlockPos pos, BlockState state) {
        return new ItemStack(state.getValue(LEVEL) == FULL ? CookieItems.GLASS_OF_COOKIE_MILK.get() : CookieItems.TALL_GLASS.get());
    }

    @Override
    protected int getAnalogOutputSignal(BlockState state, Level level, BlockPos pos) {
        return state.getValue(LEVEL);
    }

    @Override
    protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> builder) {
        builder.add(LEVEL);
    }
}
