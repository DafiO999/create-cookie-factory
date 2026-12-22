package com.buildwithoutreason.createcookiefactory.block;

import com.simibubi.create.content.contraptions.actors.seat.SeatBlock;
import com.simibubi.create.content.contraptions.actors.seat.SeatInteractionBehaviour;
import com.simibubi.create.content.contraptions.actors.seat.SeatMovementBehaviour;
import com.simibubi.create.api.behaviour.interaction.MovingInteractionBehaviour;
import com.simibubi.create.api.behaviour.movement.MovementBehaviour;
import net.minecraft.core.BlockPos;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.ItemInteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.DyeColor;
import net.minecraft.world.item.DyeItem;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.BlockHitResult;

/** One of Create's seats, round and squishy. It works on contraptions like any other. */
public class CookieCushionBlock extends SeatBlock {
    public CookieCushionBlock(Properties properties) {
        super(properties, DyeColor.ORANGE);
    }

    /** Dye would turn a seat into one of Create's own. */
    @Override
    protected ItemInteractionResult useItemOn(ItemStack stack, BlockState state, Level level, BlockPos pos, Player player,
            InteractionHand hand, BlockHitResult hit) {
        return super.useItemOn(stack.getItem() instanceof DyeItem ? ItemStack.EMPTY : stack, state, level, pos, player, hand, hit);
    }

    static void ride() {
        MovementBehaviour.REGISTRY.register(CookieBlocks.COOKIE_CUSHION.get(), new SeatMovementBehaviour());
        MovingInteractionBehaviour.REGISTRY.register(CookieBlocks.COOKIE_CUSHION.get(), new SeatInteractionBehaviour());
    }
}
