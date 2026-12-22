package com.buildwithoutreason.createcookiefactory.block;

import com.buildwithoutreason.createcookiefactory.CreateCookieFactory;
import net.minecraft.world.level.block.SoundType;
import net.minecraft.world.level.block.state.BlockBehaviour;
import net.minecraft.world.level.material.MapColor;
import net.minecraft.world.level.material.PushReaction;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.registries.DeferredBlock;
import net.neoforged.neoforge.registries.DeferredRegister;

public final class CookieBlocks {
    private static final DeferredRegister.Blocks BLOCKS = DeferredRegister.createBlocks(CreateCookieFactory.MOD_ID);

    public static final DeferredBlock<RawGiantCookieBlock> RAW_GIANT_COOKIE = BLOCKS.registerBlock("raw_giant_cookie",
            RawGiantCookieBlock::new, BlockBehaviour.Properties.of().mapColor(MapColor.SAND).strength(0.5F)
                    .sound(SoundType.SLIME_BLOCK).pushReaction(PushReaction.DESTROY));
    public static final DeferredBlock<GiantCookieBlock> GIANT_COOKIE = BLOCKS.registerBlock("giant_cookie",
            GiantCookieBlock::new, BlockBehaviour.Properties.of().mapColor(MapColor.COLOR_ORANGE).strength(0.5F)
                    .sound(SoundType.WOOL).pushReaction(PushReaction.DESTROY));
    public static final DeferredBlock<RedstoneAuraBlock> REDSTONE_AURA = BLOCKS.registerBlock("redstone_aura",
            RedstoneAuraBlock::new, BlockBehaviour.Properties.of().replaceable().noCollission().noLootTable().air()
                    .pushReaction(PushReaction.DESTROY));
    public static final DeferredBlock<LightAuraBlock> LIGHT_AURA = BLOCKS.registerBlock("light_aura",
            LightAuraBlock::new, BlockBehaviour.Properties.of().replaceable().noCollission().noLootTable().air()
                    .lightLevel(state -> 15).pushReaction(PushReaction.DESTROY));

    private CookieBlocks() {}

    public static void register(IEventBus modBus) {
        BLOCKS.register(modBus);
    }
}
