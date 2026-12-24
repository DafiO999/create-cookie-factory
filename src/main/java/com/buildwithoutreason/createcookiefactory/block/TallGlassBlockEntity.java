package com.buildwithoutreason.createcookiefactory.block;

import com.buildwithoutreason.createcookiefactory.CookieSounds;
import com.buildwithoutreason.createcookiefactory.item.CookieItem;
import com.buildwithoutreason.createcookiefactory.item.CookieItems;
import java.util.List;
import net.minecraft.core.BlockPos;
import net.minecraft.core.HolderLookup;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.state.BlockState;

/** A cookie held in milk. It is dunked after a moment, and falls in soon after that. */
public class TallGlassBlockEntity extends CookieHolderBlockEntity {
    public static final int DUNKED_AFTER = 30;
    public static final int FALLS_AFTER = 110;

    private int soaked;

    public TallGlassBlockEntity(BlockPos pos, BlockState state) {
        super(CookieBlocks.TALL_GLASS_ENTITY.get(), pos, state, 1, 1);
    }

    /** Not twice, and nothing that is soaked through already. */
    @Override
    public boolean accepts(ItemStack stack) {
        return super.accepts(stack) && !CookieItem.isDunked(stack) && !stack.is(CookieItems.SOGGY_COOKIE)
                && getBlockState().getValue(TallGlassBlock.LEVEL) > 0;
    }

    public boolean hasSunk() {
        return soaked >= FALLS_AFTER;
    }

    boolean isDunked() {
        return soaked >= DUNKED_AFTER;
    }

    @Override
    public ItemStack put(ItemStack stack) {
        soaked = 0;
        return super.put(stack);
    }

    @Override
    public ItemStack take(int count) {
        return soak(super.take(count));
    }

    @Override
    protected List<ItemStack> drops() {
        return super.drops().stream().map(this::soak).toList();
    }

    /** What the milk has made of the cookie so far. */
    private ItemStack soak(ItemStack cookie) {
        return cookie.isEmpty() || !isDunked() ? cookie : hasSunk() ? new ItemStack(CookieItems.SOGGY_COOKIE.get()) : CookieItem.dunk(cookie);
    }

    static void tick(Level level, BlockPos pos, BlockState state, TallGlassBlockEntity glass) {
        if (glass.cookies().isEmpty() || glass.hasSunk() || !(level instanceof ServerLevel serverLevel)) {
            return;
        }
        glass.soaked++;
        if (glass.soaked == DUNKED_AFTER) {
            level.playSound(null, pos, CookieSounds.DUNK.get(), SoundSource.BLOCKS, 0.6F, 1.4F);
            serverLevel.sendParticles(ParticleTypes.HAPPY_VILLAGER, pos.getX() + 0.5, pos.getY() + 0.8, pos.getZ() + 0.5, 4, 0.15, 0.1, 0.15, 0);
        } else if (glass.soaked == FALLS_AFTER) {
            level.playSound(null, pos, CookieSounds.PLOP.get(), SoundSource.BLOCKS, 1, 1);
            serverLevel.sendParticles(ParticleTypes.SPLASH, pos.getX() + 0.5, pos.getY() + 0.8, pos.getZ() + 0.5, 12, 0.1, 0, 0.1, 0.1);
            glass.changed();
        }
        glass.setChanged();
    }

    @Override
    protected void saveAdditional(CompoundTag tag, HolderLookup.Provider registries) {
        super.saveAdditional(tag, registries);
        tag.putInt("soaked", soaked);
    }

    @Override
    protected void loadAdditional(CompoundTag tag, HolderLookup.Provider registries) {
        super.loadAdditional(tag, registries);
        soaked = tag.getInt("soaked");
    }
}
