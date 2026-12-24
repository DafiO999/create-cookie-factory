package com.buildwithoutreason.createcookiefactory.item;

import com.buildwithoutreason.createcookiefactory.block.CookieBlocks;
import com.buildwithoutreason.createcookiefactory.block.TallGlassBlock;
import com.buildwithoutreason.createcookiefactory.effect.CookieMobEffects;
import java.util.List;
import java.util.Map;
import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.food.FoodProperties;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemNameBlockItem;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.item.UseAnim;
import net.minecraft.world.item.context.BlockPlaceContext;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;

/** A full glass of cookie milk. Click a block to put it down, or the air to drink it. */
public class CookieMilkItem extends ItemNameBlockItem {
    private static final int SIP_NUTRITION = 1;
    private static final int SIP_TICKS = 150;
    private static final int LONGEST_TICKS = 20 * 60 * 10;

    public CookieMilkItem(Properties properties) {
        super(CookieBlocks.TALL_GLASS.get(), properties.stacksTo(16).food(new FoodProperties.Builder()
                .nutrition(TallGlassBlock.FULL * SIP_NUTRITION).saturationModifier(0.3F).alwaysEdible()
                .usingConvertsTo(CookieItems.TALL_GLASS).build()));
    }

    /** Milk goes well with cookies: their effects last longer, though never beyond ten minutes. */
    private static void savor(LivingEntity drinker, int sips) {
        float goldenHearts = drinker.getAbsorptionAmount();
        for (MobEffectInstance active : List.copyOf(drinker.getActiveEffects())) {
            int ticks = Math.min(active.getDuration() + sips * SIP_TICKS, LONGEST_TICKS);
            // Haunted Cookies hide you and give you away for equally long, so both effects have to stretch.
            boolean stretches = active.getEffect().value().isBeneficial() || active.is(CookieMobEffects.HAUNTED);
            if (stretches && !active.isInfiniteDuration() && ticks > active.getDuration()) {
                drinker.addEffect(new MobEffectInstance(
                        active.getEffect(), ticks, active.getAmplifier(), active.isAmbient(), active.isVisible(), active.showIcon()));
            }
        }
        // Adding the effect again fills them up.
        drinker.setAbsorptionAmount(goldenHearts);
    }

    public static void sip(Player player, int sips) {
        player.getFoodData().eat(sips * SIP_NUTRITION, 0.3F);
        savor(player, sips);
    }

    @Override
    public ItemStack finishUsingItem(ItemStack stack, Level level, LivingEntity drinker) {
        if (!level.isClientSide) {
            savor(drinker, TallGlassBlock.FULL);
        }
        return super.finishUsingItem(stack, level, drinker);
    }

    @Override
    protected BlockState getPlacementState(BlockPlaceContext context) {
        BlockState state = super.getPlacementState(context);
        return state == null ? null : state.setValue(TallGlassBlock.LEVEL, TallGlassBlock.FULL);
    }

    /** The block belongs to the empty glass. */
    @Override
    public void registerBlocks(Map<Block, Item> blocks, Item item) {}

    @Override
    public UseAnim getUseAnimation(ItemStack stack) {
        return UseAnim.DRINK;
    }

    @Override
    public SoundEvent getEatingSound() {
        return SoundEvents.GENERIC_DRINK;
    }

    @Override
    public void appendHoverText(ItemStack stack, TooltipContext context, List<Component> tooltip, TooltipFlag flag) {
        tooltip.add(Component.translatable(getDescriptionId() + ".tooltip").withStyle(ChatFormatting.GRAY));
    }
}
