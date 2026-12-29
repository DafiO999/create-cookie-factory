package com.buildwithoutreason.createcookiefactory.item;

import com.buildwithoutreason.createcookiefactory.CookieConfig;
import com.buildwithoutreason.createcookiefactory.CreateCookieFactory;
import com.buildwithoutreason.createcookiefactory.client.FortuneScreen;
import io.netty.buffer.ByteBuf;
import java.util.List;
import net.minecraft.network.chat.Component;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.util.StringUtil;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResultHolder;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.level.Level;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.network.event.RegisterPayloadHandlersEvent;

/** The paper can still be written on. Baking closes the cookie around it. */
public class RawFortuneCookieItem extends Item {
    public static final int MAX_LENGTH = 100;

    public RawFortuneCookieItem(Properties properties) {
        super(properties);
    }

    static void register(IEventBus modBus) {
        modBus.addListener((RegisterPayloadHandlersEvent event) -> event.registrar("1").playToServer(Message.TYPE, Message.CODEC,
                (message, context) -> write(context.player().getItemInHand(message.offHand() ? InteractionHand.OFF_HAND : InteractionHand.MAIN_HAND),
                        message.text())));
    }

    /** Puts the text into the whole stack. A blank text leaves the paper empty. */
    public static void write(ItemStack cookies, String text) {
        if (!cookies.is(CookieItems.RAW_FORTUNE_COOKIE)) {
            return;
        }
        String clean = StringUtil.filterText(text).strip();
        if (clean.isEmpty()) {
            cookies.remove(CookieComponents.FORTUNE);
        } else {
            cookies.set(CookieComponents.FORTUNE, Component.literal(clean));
        }
    }

    @Override
    public InteractionResultHolder<ItemStack> use(Level level, Player player, InteractionHand hand) {
        ItemStack cookies = player.getItemInHand(hand);
        if (level.isClientSide) {
            FortuneScreen.open(cookies, hand);
        }
        return InteractionResultHolder.sidedSuccess(cookies, level.isClientSide);
    }

    @Override
    public void appendHoverText(ItemStack stack, TooltipContext context, List<Component> tooltip, TooltipFlag flag) {
        if (CookieConfig.showsDescriptions()) {
            tooltip.add(CookieItem.line(getDescriptionId() + ".tooltip"));
        }
    }

    /** What a player wrote for the cookies in their hand. */
    public record Message(boolean offHand, String text) implements CustomPacketPayload {
        static final Type<Message> TYPE = new Type<>(CreateCookieFactory.id("write_fortune"));
        static final StreamCodec<ByteBuf, Message> CODEC = StreamCodec.composite(ByteBufCodecs.BOOL, Message::offHand,
                ByteBufCodecs.stringUtf8(MAX_LENGTH), Message::text, Message::new);

        @Override
        public Type<Message> type() {
            return TYPE;
        }
    }
}
