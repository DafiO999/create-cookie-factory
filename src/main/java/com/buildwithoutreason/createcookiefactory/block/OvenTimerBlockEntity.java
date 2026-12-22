package com.buildwithoutreason.createcookiefactory.block;

import com.buildwithoutreason.createcookiefactory.CookieSounds;
import net.minecraft.core.BlockPos;
import net.minecraft.core.HolderLookup;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;

/** Counts down, then rings for a second. */
public class OvenTimerBlockEntity extends BlockEntity {
    public static final int STEP = 100;
    private static final int RING = 20;

    private int left;
    private int ringing;

    public OvenTimerBlockEntity(BlockPos pos, BlockState state) {
        super(CookieBlocks.OVEN_TIMER_ENTITY.get(), pos, state);
    }

    /** Five more seconds, up to a minute. */
    void wind() {
        left = Math.min(left + STEP, OvenTimerBlock.MAX_DIAL * STEP);
        show();
    }

    void reset() {
        left = 0;
        show();
    }

    private void show() {
        setChanged();
        int dial = (left + STEP - 1) / STEP;
        if (level != null && getBlockState().getValue(OvenTimerBlock.DIAL) != dial) {
            level.setBlockAndUpdate(worldPosition, getBlockState().setValue(OvenTimerBlock.DIAL, dial));
        }
    }

    static void tick(Level level, BlockPos pos, BlockState state, OvenTimerBlockEntity timer) {
        if (timer.ringing > 0 && --timer.ringing == 0) {
            OvenTimerBlock.power(level, pos, false);
        }
        if (timer.left == 0) {
            return;
        }
        timer.left--;
        timer.show();
        if (timer.left == 0) {
            timer.ringing = RING;
            OvenTimerBlock.power(level, pos, true);
            level.playSound(null, pos, CookieSounds.DING.get(), SoundSource.BLOCKS, 4, 1);
        } else if (timer.left % 20 == 0) {
            level.playSound(null, pos, CookieSounds.TICK.get(), SoundSource.BLOCKS, 0.4F, timer.left % 40 == 0 ? 1 : 0.9F);
        }
    }

    @Override
    protected void saveAdditional(CompoundTag tag, HolderLookup.Provider registries) {
        super.saveAdditional(tag, registries);
        tag.putInt("left", left);
        tag.putInt("ringing", ringing);
    }

    @Override
    protected void loadAdditional(CompoundTag tag, HolderLookup.Provider registries) {
        super.loadAdditional(tag, registries);
        left = tag.getInt("left");
        ringing = tag.getInt("ringing");
    }
}
