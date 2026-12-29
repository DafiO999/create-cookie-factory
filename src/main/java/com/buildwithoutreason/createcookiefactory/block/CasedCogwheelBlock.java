package com.buildwithoutreason.createcookiefactory.block;

import com.simibubi.create.content.kinetics.base.KineticBlockEntity;
import com.simibubi.create.content.kinetics.simpleRelays.SimpleKineticBlockEntity;
import com.simibubi.create.content.kinetics.simpleRelays.encased.EncasedCogwheelBlock;
import com.simibubi.create.content.schematics.requirement.ItemRequirement;
import java.util.function.Supplier;
import net.minecraft.core.BlockPos;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.context.UseOnContext;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.LevelReader;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.LevelEvent;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.HitResult;

/** Remembers which cogwheel is in the casing. The cogwheel shows at the sides. */
public class CasedCogwheelBlock extends EncasedCogwheelBlock {
    private final Supplier<Block> inside;

    public CasedCogwheelBlock(Properties properties, boolean large, Supplier<Block> casing, Supplier<Block> inside) {
        super(properties, large, casing);
        this.inside = inside;
    }

    /** What turns in the casing. */
    public Block inside() {
        return inside.get();
    }

    @Override
    public InteractionResult onSneakWrenched(BlockState state, UseOnContext context) {
        Level level = context.getLevel();
        if (!level.isClientSide) {
            BlockPos pos = context.getClickedPos();
            level.levelEvent(LevelEvent.PARTICLES_DESTROY_BLOCK, pos, Block.getId(state));
            KineticBlockEntity.switchToBlockState(level, pos, inside().defaultBlockState().setValue(AXIS, state.getValue(AXIS)));
        }
        return InteractionResult.SUCCESS;
    }

    @Override
    public ItemStack getCloneItemStack(BlockState state, HitResult target, LevelReader level, BlockPos pos, Player player) {
        boolean end = target instanceof BlockHitResult hit && hit.getDirection().getAxis() == state.getValue(AXIS);
        return new ItemStack(end ? getCasing() : inside());
    }

    @Override
    public ItemRequirement getRequiredItems(BlockState state, BlockEntity entity) {
        return ItemRequirement.of(inside().defaultBlockState(), entity);
    }

    @Override
    public BlockEntityType<? extends SimpleKineticBlockEntity> getBlockEntityType() {
        return CookieKinetics.CASED_COGWHEEL_ENTITY.get();
    }
}
