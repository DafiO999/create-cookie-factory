package com.buildwithoutreason.createcookiefactory.block;

import java.util.ArrayList;
import java.util.List;
import net.minecraft.core.BlockPos;
import net.minecraft.core.HolderLookup;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.util.Mth;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;
import net.neoforged.neoforge.client.model.data.ModelData;
import net.neoforged.neoforge.client.model.data.ModelProperty;

/** Shows a pile that grows with the number of cookies. The pile is part of the block's model, so it costs nothing to look at. */
public class CookieJarBlockEntity extends CookieHolderBlockEntity {
    /** One cookie for each that shows, from the bottom up. */
    public static final ModelProperty<List<ItemStack>> PILE = new ModelProperty<>();

    private static final int SLOTS = 4;
    private static final int LOOSE = 8;
    private static final int HIGHEST_PILE = 16;
    private static final int CAPACITY = SLOTS * Item.DEFAULT_MAX_STACK_SIZE;

    private List<ItemStack> pile = List.of();

    public CookieJarBlockEntity(BlockPos pos, BlockState state) {
        super(CookieBlocks.COOKIE_JAR_ENTITY.get(), pos, state, SLOTS, Item.DEFAULT_MAX_STACK_SIZE);
    }

    /** Each stack shows its share. */
    public List<ItemStack> pile() {
        List<ItemStack> cookies = cookies();
        int total = cookies.stream().mapToInt(ItemStack::getCount).sum();
        int shown = Math.min(total, LOOSE + Mth.positiveCeilDiv(Math.max(total - LOOSE, 0) * (HIGHEST_PILE - LOOSE), CAPACITY - LOOSE));
        List<ItemStack> pile = new ArrayList<>();
        for (int i = 0; i < shown; i++) {
            pile.add(at(cookies, i * total / shown).copyWithCount(1));
        }
        return pile;
    }

    private static ItemStack at(List<ItemStack> cookies, int index) {
        for (ItemStack cookie : cookies) {
            index -= cookie.getCount();
            if (index < 0) {
                return cookie;
            }
        }
        return cookies.getLast();
    }

    @Override
    public ModelData getModelData() {
        return ModelData.of(PILE, pile);
    }

    /** Redraws the block, but only if the pile looks different. */
    private void arrange() {
        List<ItemStack> arranged = pile();
        if (!ItemStack.listMatches(pile, arranged)) {
            pile = arranged;
            requestModelDataUpdate();
            if (level != null && level.isClientSide) {
                level.sendBlockUpdated(worldPosition, getBlockState(), getBlockState(), Block.UPDATE_CLIENTS);
            }
        }
    }

    @Override
    protected void changed() {
        super.changed();
        if (level != null && level.isClientSide) {
            arrange();
        }
    }

    @Override
    protected void loadAdditional(CompoundTag tag, HolderLookup.Provider registries) {
        super.loadAdditional(tag, registries);
        arrange();
    }
}
