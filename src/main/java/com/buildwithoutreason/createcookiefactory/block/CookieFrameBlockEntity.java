package com.buildwithoutreason.createcookiefactory.block;

import net.minecraft.core.BlockPos;
import net.minecraft.core.HolderLookup;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.world.level.block.state.BlockState;
import org.jetbrains.annotations.Nullable;

/** A framed cookie and the words on its plaque. */
public class CookieFrameBlockEntity extends CookieHolderBlockEntity {
    @Nullable
    private Component title;

    public CookieFrameBlockEntity(BlockPos pos, BlockState state) {
        super(CookieBlocks.COOKIE_FRAME_ENTITY.get(), pos, state, 1, 1);
    }

    public Component title() {
        return title != null ? title : Component.translatable("block.create_cookie_factory.cookie_frame.title");
    }

    public void setTitle(Component title) {
        this.title = title;
        changed();
    }

    @Override
    protected void saveAdditional(CompoundTag tag, HolderLookup.Provider registries) {
        super.saveAdditional(tag, registries);
        if (title != null) {
            tag.putString("title", Component.Serializer.toJson(title, registries));
        }
    }

    @Override
    protected void loadAdditional(CompoundTag tag, HolderLookup.Provider registries) {
        super.loadAdditional(tag, registries);
        title = tag.contains("title") ? parseCustomNameSafe(tag.getString("title"), registries) : null;
    }
}
