package com.buildwithoutreason.createcookiefactory.item;

import com.buildwithoutreason.createcookiefactory.CookieSounds;
import java.util.List;
import java.util.function.Consumer;
import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResultHolder;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.ShieldItem;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.level.Level;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.event.entity.living.LivingShieldBlockEvent;
import org.jetbrains.annotations.Nullable;

/** Every blow it stops, however hard, takes one bite. So does its owner, when sneaking and hungry. */
public class CookieShieldItem extends ShieldItem {
    private static final int BITES = 12;
    private static final int BITE_NUTRITION = 2;
    private static final int BITE_PAUSE = 20;

    public CookieShieldItem(Properties properties) {
        super(properties.durability(BITES));
    }

    public static void register(IEventBus gameBus) {
        gameBus.addListener(CookieShieldItem::block);
    }

    /** Weak hits leave vanilla shields unharmed. */
    private static void block(LivingShieldBlockEvent event) {
        LivingEntity blocker = event.getEntity();
        if (event.getBlocked() && blocker.getUseItem().getItem() instanceof CookieShieldItem) {
            event.setShieldDamage(Math.max(event.shieldDamage(), MINIMUM_DURABILITY_DAMAGE));
            blocker.level().playSound(null, blocker, CookieSounds.BREAK.get(), SoundSource.PLAYERS, 1, 1);
        }
    }

    @Override
    public <T extends LivingEntity> int damageItem(ItemStack stack, int amount, @Nullable T entity, Consumer<Item> onBroken) {
        return Math.min(amount, 1);
    }

    @Override
    public InteractionResultHolder<ItemStack> use(Level level, Player player, InteractionHand hand) {
        ItemStack shield = player.getItemInHand(hand);
        if (!player.isSecondaryUseActive() || !player.canEat(false)) {
            return super.use(level, player, hand);
        }
        if (!level.isClientSide) {
            player.getFoodData().eat(BITE_NUTRITION, 0.2F);
            level.playSound(null, player, SoundEvents.GENERIC_EAT, SoundSource.PLAYERS, 0.8F, 1);
            shield.hurtAndBreak(1, player, LivingEntity.getSlotForHand(hand));
        }
        player.getCooldowns().addCooldown(this, BITE_PAUSE);
        return InteractionResultHolder.sidedSuccess(shield, level.isClientSide);
    }

    @Override
    public boolean isValidRepairItem(ItemStack shield, ItemStack repair) {
        return repair.is(Items.COOKIE);
    }

    @Override
    public void appendHoverText(ItemStack stack, TooltipContext context, List<Component> tooltip, TooltipFlag flag) {
        tooltip.add(Component.translatable(getDescriptionId() + ".tooltip").withStyle(ChatFormatting.GRAY));
    }
}
