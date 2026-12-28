package com.theomachy.client;

import com.theomachy.Theomachy;
import com.theomachy.client.fx.FxEngine;
import com.theomachy.god.God;
import com.theomachy.god.Power;
import com.theomachy.god.Powers;
import com.theomachy.net.SyncMsg;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.Mth;
import net.minecraftforge.client.gui.overlay.ForgeGui;
import net.minecraftforge.client.gui.overlay.IGuiOverlay;

/** The powers, how soon each can be used again, and how much ichor is left. */
final class Hud implements IGuiOverlay {
    static final ResourceLocation ICONS = new ResourceLocation(Theomachy.ID, "textures/gui/icons.png");
    private static final int S = 22;
    private float ichor;
    private int[] seen = new int[5];
    private int[] flash = new int[5];
    private int last;

    /** One of the small pictures, in a colour: row is the god, column 0 their sign and then their powers. */
    static void icon(GuiGraphics g, int row, int col, int x, int y, int s, int rgb, float a) {
        g.setColor((rgb >> 16 & 255) / 255f, (rgb >> 8 & 255) / 255f, (rgb & 255) / 255f, a);
        // six to a god, one after another, eight across
        int i = row * 6 + col;
        g.blit(ICONS, x, y, s, s, i % 8 * 64f, i / 8 * 64f, 64, 64, 512, 4096);
        g.setColor(1, 1, 1, 1);
    }

    static void plate(GuiGraphics g, int x, int y, int w, int h, int edge, int in) {
        g.fill(x + 1, y, x + w - 1, y + h, edge);
        g.fill(x, y + 1, x + w, y + h - 1, edge);
        g.fillGradient(x + 1, y + 1, x + w - 1, y + h - 1, in, in & 0xff000000 | (in & 0xfefefe) >> 1);
    }

    @Override
    public void render(ForgeGui gui, GuiGraphics g, float pt, int w, int h) {
        Minecraft mc = Minecraft.getInstance();
        int f = FxEngine.flash(pt);
        if (f != 0) {
            g.fill(0, 0, w, h, f);
        }
        SyncMsg m = ClientGods.own();
        God god = ClientGods.god(mc.player);
        if (m == null || god == null || mc.options.hideGui || mc.player.isSpectator()) {
            return;
        }
        Font font = mc.font;
        Power[] all = Powers.of(god);
        this.ichor += (m.ichor() - this.ichor) * 0.12f;
        int x0 = w - 5 * (S + 2) - 3, y0 = h - S - 4;
        boolean step = mc.gui.getGuiTicks() != this.last;
        this.last = mc.gui.getGuiTicks();
        // ichor: gold, the blood of the gods
        int bw = 5 * (S + 2) - 2;
        g.fill(x0 - 1, y0 - 8, x0 + bw + 1, y0 - 2, 0xC0100C08);
        int fill = (int) (bw * Mth.clamp(this.ichor / 100f, 0, 1));
        g.fillGradient(x0, y0 - 7, x0 + fill, y0 - 3, 0xFFFFE9A0, 0xFFD08A20);
        if (fill > 2) {
            g.fill(x0, y0 - 7, x0 + fill, y0 - 6, 0x80FFFFFF);
        }
        if (m.faith() > 0) {
            Component c = Component.translatable("theomachy.faith", m.faith());
            g.pose().pushPose();
            g.pose().translate(x0 + bw, y0 - 15, 0);
            g.pose().scale(0.75f, 0.75f, 1);
            g.drawString(font, c, -font.width(c), 0, 0xFFF0E0B0, true);
            g.pose().popPose();
        }
        if (god.titan()) {
            Component c = Component.translatable(ClientGods.is(mc.player, com.theomachy.god.Divine.GIANT) ? "theomachy.shrink" : "theomachy.grow", Keys.GROW.getTranslatedKeyMessage());
            g.pose().pushPose();
            g.pose().translate(x0, y0 - 15, 0);
            g.pose().scale(0.75f, 0.75f, 1);
            g.drawString(font, c, 0, 0, 0xFF000000 | god.light, true);
            g.pose().popPose();
        }
        for (int i = 0; i < 5; i++) {
            int x = x0 + i * (S + 2), y = y0, wait = m.waits()[i];
            if (step) {
                this.flash[i] = Math.max(0, this.flash[i] - 1);
                if (this.seen[i] > 0 && wait == 0) {
                    this.flash[i] = 8;
                }
                this.seen[i] = wait;
            }
            boolean poor = m.ichor() < all[i].cost(), ready = wait == 0 && !poor;
            int edge = ready ? 0xFF000000 | (i == 4 ? 0xFFD66A : god.main) : 0xFF3A3630;
            plate(g, x, y, S, S, edge, i == 4 ? 0xE0302412 : 0xE0181420);
            icon(g, god.ordinal(), i + 1, x + 2, y + 2, S - 4, poor ? 0x8A5A5A : ready ? god.light : 0x9A948C, ready ? 1 : 0.75f);
            if (wait > 0) {
                float left = Mth.clamp(wait / (float) Math.max(8, all[i].again()), 0, 1);
                g.fill(x + 1, y + S - 1 - (int) ((S - 2) * left), x + S - 1, y + S - 1, 0x90000000);
                if (wait > 20) {
                    String s = Integer.toString((wait + 19) / 20);
                    g.drawString(font, s, x + S / 2 - font.width(s) / 2, y + S / 2 - 4, 0xFFFFFFFF, true);
                }
            }
            if (this.flash[i] > 0) {
                g.fill(x + 1, y + 1, x + S - 1, y + S - 1, (int) (this.flash[i] / 8f * 150) << 24 | god.light);
            }
            g.pose().pushPose();
            g.pose().translate(x + 1.5f, y + 1.5f, 200);
            g.pose().scale(0.5f, 0.5f, 1);
            g.drawString(font, Keys.POWERS[i].getTranslatedKeyMessage(), 0, 0, 0xFFFFFFFF, true);
            g.pose().popPose();
        }
    }
}
