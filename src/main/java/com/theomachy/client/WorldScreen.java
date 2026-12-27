package com.theomachy.client;

import com.theomachy.god.God;
import com.theomachy.net.AskMsg;
import com.theomachy.net.SyncMsg;
import com.theomachy.world.Myth;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.resources.sounds.SimpleSoundInstance;
import net.minecraft.network.chat.Component;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.util.FormattedCharSequence;

/** The first question: leave the world as it is, or put the myths in it. */
public class WorldScreen extends Screen {
    private static final int SIGN = 14;

    public WorldScreen() {
        super(Component.translatable("theomachy.first"));
    }

    private int card(double mx, double my) {
        int w = Math.min(190, (this.width - 30) / 2), h = Math.min(130, this.height - 70), y = (this.height - h) / 2 + 4;
        for (int i = 0; i < 2; i++) {
            int x = this.width / 2 + (i == 0 ? -w - 5 : 5);
            if (mx >= x && mx < x + w && my >= y && my < y + h) {
                return i;
            }
        }
        return -1;
    }

    @Override
    public void render(GuiGraphics g, int mx, int my, float pt) {
        renderBackground(g);
        int w = Math.min(190, (this.width - 30) / 2), h = Math.min(130, this.height - 70), y = (this.height - h) / 2 + 4, over = card(mx, my);
        g.pose().pushPose();
        g.pose().translate(this.width / 2f, y - 26, 0);
        g.pose().scale(1.5f, 1.5f, 1);
        g.drawCenteredString(this.font, this.title, 0, 0, 0xFFF0E0B0);
        g.pose().popPose();
        SyncMsg m = ClientGods.own();
        for (int i = 0; i < 2; i++) {
            int x = this.width / 2 + (i == 0 ? -w - 5 : 5), c = i == 0 ? 0x8FCB6A : 0xF4C95A;
            boolean now = m != null && m.mode() == i + 1;
            Hud.plate(g, x, y, w, h, 0xFF000000 | (i == over || now ? c : 0x5A5448), i == 0 ? 0xF0203018 : 0xF0382810);
            Hud.icon(g, i == 0 ? God.DEMETER.ordinal() : SIGN, 0, x + w / 2 - 20, y + 8, 40, c, i == over ? 1 : 0.85f);
            String k = i == 0 ? "theomachy.first.plain" : "theomachy.first.myth";
            g.drawCenteredString(this.font, Component.translatable(k), x + w / 2, y + 54, 0xFFFFFFFF);
            int yy = y + 70;
            for (FormattedCharSequence l : this.font.split(Component.translatable(k + ".about"), w - 14)) {
                if (yy < y + h - 8) {
                    g.drawString(this.font, l, x + 7, yy, 0xFFC8C0B0, false);
                }
                yy += 10;
            }
        }
        g.drawCenteredString(this.font, Component.translatable("theomachy.first.about"), this.width / 2, y + h + 8, 0xFFA8A090);
        super.render(g, mx, my, pt);
    }

    @Override
    public boolean mouseClicked(double mx, double my, int b) {
        int c = card(mx, my);
        if (c < 0) {
            return super.mouseClicked(mx, my, b);
        }
        this.minecraft.getSoundManager().play(SimpleSoundInstance.forUI(SoundEvents.UI_BUTTON_CLICK, c == 0 ? 1.0f : 0.7f));
        ClientGods.ask(AskMsg.WORLD, c == 0 ? Myth.PLAIN : Myth.MYTH);
        // and then, who are you?
        this.minecraft.setScreen(ClientGods.god(this.minecraft.player) == null ? new GodScreen() : null);
        return true;
    }

    @Override
    public boolean isPauseScreen() {
        return false;
    }
}
