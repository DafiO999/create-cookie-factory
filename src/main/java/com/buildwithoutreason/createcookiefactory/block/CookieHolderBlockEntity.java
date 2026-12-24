package com.buildwithoutreason.createcookiefactory.block;

import com.buildwithoutreason.createcookiefactory.item.Sandwich;
import java.util.ArrayList;
import java.util.List;
import net.minecraft.core.BlockPos;
import net.minecraft.core.HolderLookup;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.protocol.game.ClientboundBlockEntityDataPacket;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockState;
import net.neoforged.neoforge.items.ItemHandlerHelper;
import net.neoforged.neoforge.items.ItemStackHandler;

/** Holds cookies that everyone can see. */
public class CookieHolderBlockEntity extends BlockEntity {
    public static final int JAR_SLOTS = 4;

    protected final ItemStackHandler items;

    protected CookieHolderBlockEntity(BlockEntityType<?> type, BlockPos pos, BlockState state, int slots, int limit) {
        super(type, pos, state);
        items = new ItemStackHandler(slots) {
            @Override
            public boolean isItemValid(int slot, ItemStack stack) {
                return accepts(stack);
            }

            @Override
            public int getSlotLimit(int slot) {
                return limit;
            }

            @Override
            protected void onContentsChanged(int slot) {
                changed();
            }
        };
    }

    public static CookieHolderBlockEntity stand(BlockPos pos, BlockState state) {
        return new CookieHolderBlockEntity(CookieBlocks.COOKIE_STAND_ENTITY.get(), pos, state, 1, 1);
    }

    public static CookieHolderBlockEntity jar(BlockPos pos, BlockState state) {
        return new CookieHolderBlockEntity(CookieBlocks.COOKIE_JAR_ENTITY.get(), pos, state, JAR_SLOTS, Item.DEFAULT_MAX_STACK_SIZE);
    }

    public boolean accepts(ItemStack stack) {
        return stack.is(Sandwich.COOKIES);
    }

    public ItemStackHandler items() {
        return items;
    }

    /** The stacks inside, oldest first. */
    public List<ItemStack> cookies() {
        List<ItemStack> cookies = new ArrayList<>();
        for (int slot = 0; slot < items.getSlots(); slot++) {
            if (!items.getStackInSlot(slot).isEmpty()) {
                cookies.add(items.getStackInSlot(slot));
            }
        }
        return cookies;
    }

    /** What falls out when the block breaks. */
    protected List<ItemStack> drops() {
        return cookies().stream().map(ItemStack::copy).toList();
    }

    /** Puts in as many as fit and returns the rest. */
    public ItemStack put(ItemStack stack) {
        return ItemHandlerHelper.insertItemStacked(items, stack, false);
    }

    /** Takes from the top. */
    public ItemStack take(int count) {
        for (int slot = items.getSlots() - 1; slot >= 0; slot--) {
            ItemStack taken = items.extractItem(slot, count, false);
            if (!taken.isEmpty()) {
                return taken;
            }
        }
        return ItemStack.EMPTY;
    }

    protected void changed() {
        setChanged();
        if (level != null && !level.isClientSide) {
            level.sendBlockUpdated(worldPosition, getBlockState(), getBlockState(), Block.UPDATE_CLIENTS);
        }
    }

    @Override
    protected void saveAdditional(CompoundTag tag, HolderLookup.Provider registries) {
        super.saveAdditional(tag, registries);
        tag.put("items", items.serializeNBT(registries));
    }

    @Override
    protected void loadAdditional(CompoundTag tag, HolderLookup.Provider registries) {
        super.loadAdditional(tag, registries);
        items.deserializeNBT(registries, tag.getCompound("items"));
    }

    @Override
    public CompoundTag getUpdateTag(HolderLookup.Provider registries) {
        return saveWithoutMetadata(registries);
    }

    @Override
    public ClientboundBlockEntityDataPacket getUpdatePacket() {
        return ClientboundBlockEntityDataPacket.create(this);
    }
}
