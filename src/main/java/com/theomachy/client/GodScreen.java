package com.theomachy.client;

import com.theomachy.god.God;
import com.theomachy.net.AskMsg;
import com.theomachy.net.SyncMsg;
import com.theomachy.world.Myth;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.gui.screens.inventory.InventoryScreen;
import net.minecraft.client.resources.sounds.SimpleSoundInstance;
import net.minecraft.network.chat.Component;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.util.FormattedCharSequence;

import java.util.List;

/** Where you choose who to be. Every god can be looked at, in their own robes, before you become them. */
public class GodScreen extends Screen {
    private static final int CELL = 13, ACROSS = 14, DOWN = 6, WIDE = CELL * ACROSS, ROW = 18;
    private God look;
    private Button become;
    private int left, top, side;
    private float shown;

    public GodScreen() {
        super(Component.translatable("theomachy.menu"));
        God now = ClientGods.god(net.minecraft.client.Minecraft.getInstance().player);
        this.look = now == null ? God.ZEUS : now;
    }

    @Override
    protected void init() {
        int wide = Math.min(this.width - 12, 400);
        this.left = (this.width - wide) / 2;
        this.top = Math.max(4, (this.height - 236) / 2);
        this.side = this.left + WIDE + 11;
        int rw = this.left + wide - this.side, y = Math.min(this.height - 24, this.top + 210);
        this.become = addRenderableWidget(Button.builder(Component.empty(), b -> {
            ClientGods.ask(AskMsg.GOD, this.look.ordinal());
            onClose();
        }).bounds(this.side, y, rw - 66, 20).build());
        addRenderableWidget(Button.builder(Component.translatable("theomachy.menu.mortal"), b -> {
            ClientGods.ask(AskMsg.GOD, -1);
            onClose();
        }).bounds(this.side + rw - 62, y, 62, 20).build());
        SyncMsg m = ClientGods.own();
        boolean myth = m != null && m.mode() == Myth.MYTH;
        int x = this.left;
        if (myth) {
            String[] go = { "men", "olympus", "under" };
            int[] bw = { 35, 46, 62 };
            for (int i = 0; i < 3; i++) {
                int to = i;
                addRenderableWidget(Button.builder(Component.translatable("theomachy.menu." + go[i]), b -> {
                    ClientGods.ask(AskMsg.TRAVEL, to);
                    onClose();
                }).bounds(x, y, bw[i], 20).build());
                x += bw[i] + 1;
            }
        }
        addRenderableWidget(Button.builder(Component.translatable("theomachy.menu.world"), b -> this.minecraft.setScreen(new WorldScreen())).bounds(x, y, myth ? 29 : 60, 20).build());
    }

    private int cell(double mx, double my) {
        int x = (int) (mx - this.left) / CELL, y = (int) (my - this.top - 14) / CELL;
        return mx >= this.left && my >= this.top + 14 && x < ACROSS && y < DOWN ? y * ACROSS + x : -1;
    }

    /** Where the list of powers begins. */
    private int powers() {
        return this.top + 14 + DOWN * CELL + 26;
    }

    private int power(double mx, double my) {
        int i = (int) Math.floor((my - powers()) / ROW);
        return mx >= this.left && mx < this.left + WIDE && i >= 0 && i < 5 ? i : -1;
    }

    @Override
    public boolean mouseClicked(double mx, double my, int button) {
        int c = cell(mx, my);
        if (c >= 0 && c < God.ALL.length) {
            if (this.look != God.ALL[c]) {
                this.look = God.ALL[c];
                this.shown = 0;
                this.minecraft.getSoundManager().play(SimpleSoundInstance.forUI(SoundEvents.UI_BUTTON_CLICK, 0.9f + c * 0.025f));
            }
            return true;
        }
        int p = power(mx, my);
        if (p >= 0 && this.look == ClientGods.god(this.minecraft.player)) {
            // for anyone without a keyboard: powers can be used from here too
            Keys.next = p;
            onClose();
            return true;
        }
        return super.mouseClicked(mx, my, button);
    }

    @Override
    public void render(GuiGraphics g, int mx, int my, float pt) {
        renderBackground(g);
        this.shown = Math.min(1, this.shown + 0.08f);
        God now = ClientGods.god(this.minecraft.player);
        g.drawString(this.font, this.title, this.left, this.top + 2, 0xFFF0E0B0, true);
        int over = cell(mx, my);
        for (int i = 0; i < God.ALL.length; i++) {
            God q = God.ALL[i];
            int x = this.left + i % ACROSS * CELL, y = this.top + 14 + i / ACROSS * CELL;
            boolean on = q == this.look, hot = i == over;
            Hud.plate(g, x, y, CELL - 2, CELL - 2, 0xFF000000 | (on ? q.light : q == now ? 0xFFD66A : hot ? 0xB0A890 : 0x4A443A), on ? 0xF0000000 | (q.main & 0xfefefe) >> 1 : 0xE0181420);
            Hud.icon(g, i, 0, x + 1, y + 1, CELL - 4, on ? 0xFFFFFF : q.light, on || hot ? 1 : 0.8f);
        }
        // the name, and what they're god of
        int y = this.top + 14 + DOWN * CELL + 1;
        g.pose().pushPose();
        g.pose().translate(this.left, y, 0);
        g.pose().scale(1.35f, 1.35f, 1);
        g.drawString(this.font, this.look.title(), 0, 0, 0xFFFFFFFF, true);
        g.pose().popPose();
        List<FormattedCharSequence> about = this.font.split(this.look.about(), (int) (WIDE / 0.75f));
        g.pose().pushPose();
        g.pose().translate(this.left, y + 12, 0);
        g.pose().scale(0.75f, 0.75f, 1);
        for (int i = 0; i < Math.min(2, about.size()); i++) {
            g.drawString(this.font, about.get(i), 0, i * 9, 0xFFC8C0B0, true);
        }
        g.pose().popPose();
        int py = powers(), hot = power(mx, my);
        for (int i = 0; i < 5; i++) {
            int yy = py + i * ROW;
            Hud.plate(g, this.left, yy, WIDE - 2, ROW - 1, i == 4 ? 0xFF8A6A2A : i == hot ? 0xFF000000 | this.look.main : 0xFF3A3630, i == 4 ? 0xE0302412 : 0xE0181420);
            Hud.icon(g, this.look.ordinal(), i + 1, this.left + 3, yy + 1, 16, this.look.light, 1);
            g.drawString(this.font, this.look.power(i), this.left + 24, yy + 2, i == 4 ? 0xFFFFD66A : 0xFFFFFFFF, true);
            Component k = Keys.POWERS[i].getTranslatedKeyMessage();
            g.drawString(this.font, k, this.left + WIDE - 7 - this.font.width(k), yy + 2, 0xFFA8A090, true);
            g.pose().pushPose();
            g.pose().translate(this.left + 24, yy + 12, 0);
            g.pose().scale(0.5f, 0.5f, 1);
            List<FormattedCharSequence> l = this.font.split(this.look.powerAbout(i), (WIDE - 30) * 2);
            if (!l.isEmpty()) {
                g.drawString(this.font, l.get(0), 0, 0, 0xFFB8B0A0, false);
            }
            g.pose().popPose();
        }
        // you, as them
        int rx = this.side, rw = Math.min(this.width - 12, 400) + this.left - this.side, ry = this.top + 14, rh = Math.min(this.height - 28, this.top + 206) - ry;
        Hud.plate(g, rx, ry, rw, rh, 0xFF000000 | this.look.main, 0xF0000000 | (this.look.main & 0xfcfcfc) >> 2);
        Hud.icon(g, this.look.ordinal(), 0, rx + rw / 2 - 60, ry + rh / 2 - 60, 120, this.look.light, 0.13f);
        g.enableScissor(rx + 1, ry + 1, rx + rw - 1, ry + rh - 1);
        ClientGods.dressing = true;
        ClientGods.trying = this.look;
        try {
            int s = Math.min(78, rh * 2 / 5);
            InventoryScreen.renderEntityInInventoryFollowsMouse(g, rx + rw / 2, ry + rh - 18, s, rx + rw / 2f - mx, ry + rh * 0.35f - my, this.minecraft.player);
        } finally {
            ClientGods.dressing = false;
        }
        g.disableScissor();
        this.become.setMessage(Component.translatable(this.look == now ? "theomachy.menu.now" : "theomachy.menu.become", this.look.title()));
        this.become.active = this.look != now;
        super.render(g, mx, my, pt);
        if (hot >= 0) {
            g.renderTooltip(this.font, this.font.split(this.look.powerAbout(hot), 170), mx, my);
        } else if (over >= 0 && over < God.ALL.length) {
            g.renderTooltip(this.font, God.ALL[over].title(), mx, my);
        }
    }

    @Override
    public boolean isPauseScreen() {
        return false;
    }

    @Override
    public boolean keyPressed(int key, int scan, int mods) {
        if (Keys.MENU.matches(key, scan)) {
            onClose();
            return true;
        }
        return super.keyPressed(key, scan, mods);
    }
}
