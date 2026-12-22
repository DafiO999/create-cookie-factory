package com.buildwithoutreason.createcookiefactory.block;

import com.buildwithoutreason.createcookiefactory.effect.CookieMobEffects;
import com.mojang.serialization.MapCodec;
import net.minecraft.world.level.block.AirBlock;

/** Lights up the dark around a radiant player. */
public class LightAuraBlock extends AuraBlock {
    public static final MapCodec<AirBlock> CODEC = simpleCodec(LightAuraBlock::new);

    public LightAuraBlock(Properties properties) {
        super(properties, CookieMobEffects.RADIANT);
    }

    @Override
    public MapCodec<AirBlock> codec() {
        return CODEC;
    }
}
