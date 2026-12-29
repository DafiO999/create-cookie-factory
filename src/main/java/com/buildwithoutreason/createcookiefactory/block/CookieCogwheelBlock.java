package com.buildwithoutreason.createcookiefactory.block;

import com.simibubi.create.content.kinetics.base.KineticBlockEntity;
import com.simibubi.create.content.kinetics.simpleRelays.CogWheelBlock;
import net.minecraft.world.level.block.entity.BlockEntityType;

/** Meshes with any cogwheel. Create draws its own block entity type with its own models, so this one has another. */
public class CookieCogwheelBlock extends CogWheelBlock {
    public CookieCogwheelBlock(boolean large, Properties properties) {
        super(large, properties);
    }

    @Override
    public BlockEntityType<? extends KineticBlockEntity> getBlockEntityType() {
        return CookieKinetics.COGWHEEL_ENTITY.get();
    }
}
