package com.buildwithoutreason.createcookiefactory.client;

import com.buildwithoutreason.createcookiefactory.item.CookieComponents;
import com.buildwithoutreason.createcookiefactory.item.RawFortuneCookieItem;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.components.EditBox;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.chat.CommonComponents;
import net.minecraft.network.chat.Component;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.item.ItemStack;
import net.neoforged.neoforge.network.PacketDistributor;
import org.lwjgl.glfw.GLFW;

/** Where a player writes the message of the raw fortune cookies in their hand. */
public final class FortuneScreen extends Screen {
    private static final int WIDTH = 300;
    private static final Component TITLE = Component.translatable("screen.create_cookie_factory.fortune");

    private final InteractionHand hand;
    private final String old;
    private EditBox text;

    private FortuneScreen(String old, InteractionHand hand) {
        super(TITLE);
        this.old = old;
        this.hand = hand;
    }

    public static void open(ItemStack cookies, InteractionHand hand) {
        Component message = cookies.get(CookieComponents.FORTUNE);
        Minecraft.getInstance().setScreen(new FortuneScreen(message == null ? "" : message.getString(), hand));
    }

    @Override
    protected void init() {
        // Resizing the window builds the screen again.
        String written = text == null ? old : text.getValue();
        int left = (width - WIDTH) / 2;
        text = new EditBox(font, left, height / 2 - 20, WIDTH, 20, TITLE);
        text.setMaxLength(RawFortuneCookieItem.MAX_LENGTH);
        text.setValue(written);
        addRenderableWidget(text);
        setInitialFocus(text);
        addRenderableWidget(Button.builder(CommonComponents.GUI_DONE, button -> done()).bounds(left, height / 2 + 12, WIDTH / 2 - 4, 20).build());
        addRenderableWidget(Button.builder(CommonComponents.GUI_CANCEL, button -> onClose())
                .bounds(left + WIDTH / 2 + 4, height / 2 + 12, WIDTH / 2 - 4, 20).build());
    }

    private void done() {
        PacketDistributor.sendToServer(new RawFortuneCookieItem.Message(hand == InteractionHand.OFF_HAND, text.getValue()));
        onClose();
    }

    @Override
    public boolean keyPressed(int key, int scanCode, int modifiers) {
        if (getFocused() == text && (key == GLFW.GLFW_KEY_ENTER || key == GLFW.GLFW_KEY_KP_ENTER)) {
            done();
            return true;
        }
        return super.keyPressed(key, scanCode, modifiers);
    }

    @Override
    public void render(GuiGraphics graphics, int mouseX, int mouseY, float partialTick) {
        super.render(graphics, mouseX, mouseY, partialTick);
        graphics.drawCenteredString(font, title, width / 2, height / 2 - 40, 0xFFFFFF);
    }

    @Override
    public boolean isPauseScreen() {
        return false;
    }
}
