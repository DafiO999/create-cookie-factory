package com.buildwithoutreason.createcookiefactory.block;

import net.minecraft.core.BlockPos;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.ItemInteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.EntityBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.pathfinder.PathComputationType;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.VoxelShape;
import net.neoforged.neoforge.items.ItemHandlerHelper;

/** A block you put cookies in with a click and take them out of with another. */
public abstract class CookieHolderBlock extends Block implements EntityBlock {
    private final VoxelShape shape;

    protected CookieHolderBlock(Properties properties, VoxelShape shape) {
        super(properties);
        this.shape = shape;
    }

    /** Puts in what the player holds. */
    static ItemInteractionResult put(ItemStack stack, Level level, BlockPos pos, Player player) {
        if (!(level.getBlockEntity(pos) instanceof CookieHolderBlockEntity holder) || !holder.accepts(stack)
                || ItemHandlerHelper.insertItemStacked(holder.items(), stack.copy(), true).getCount() == stack.getCount()) {
            return ItemInteractionResult.PASS_TO_DEFAULT_BLOCK_INTERACTION;
        }
        if (!level.isClientSide) {
            int left = holder.put(stack.copy()).getCount();
            stack.consume(stack.getCount() - left, player);
        }
        return ItemInteractionResult.sidedSuccess(level.isClientSide);
    }

    /** Gives the player up to this many of the top cookie. */
    static InteractionResult take(Level level, BlockPos pos, Player player, int count) {
        if (!(level.getBlockEntity(pos) instanceof CookieHolderBlockEntity holder) || holder.cookies().isEmpty()) {
            return InteractionResult.PASS;
        }
        if (!level.isClientSide) {
            ItemHandlerHelper.giveItemToPlayer(player, holder.take(count), player.getInventory().selected);
        }
        return InteractionResult.sidedSuccess(level.isClientSide);
    }

    static void drop(BlockState state, Level level, BlockPos pos, BlockState newState) {
        if (!state.is(newState.getBlock()) && level.getBlockEntity(pos) instanceof CookieHolderBlockEntity holder) {
            holder.cookies().forEach(cookie -> popResource(level, pos, cookie.copy()));
        }
    }

    @Override
    protected ItemInteractionResult useItemOn(ItemStack stack, BlockState state, Level level, BlockPos pos, Player player,
            InteractionHand hand, BlockHitResult hit) {
        return put(stack, level, pos, player);
    }

    @Override
    protected void onRemove(BlockState state, Level level, BlockPos pos, BlockState newState, boolean moved) {
        if (!moved) {
            drop(state, level, pos, newState);
        }
        super.onRemove(state, level, pos, newState, moved);
    }

    @Override
    protected VoxelShape getShape(BlockState state, BlockGetter level, BlockPos pos, CollisionContext context) {
        return shape;
    }

    @Override
    protected boolean hasAnalogOutputSignal(BlockState state) {
        return true;
    }

    @Override
    protected int getAnalogOutputSignal(BlockState state, Level level, BlockPos pos) {
        return level.getBlockEntity(pos) instanceof CookieHolderBlockEntity holder
                ? ItemHandlerHelper.calcRedstoneFromInventory(holder.items()) : 0;
    }

    @Override
    protected boolean isPathfindable(BlockState state, PathComputationType type) {
        return false;
    }
}
