package com.theomachy.client;

import com.theomachy.god.Divine;
import com.theomachy.god.God;
import com.theomachy.net.AskMsg;
import com.theomachy.net.Net;
import com.theomachy.net.SyncMsg;
import com.theomachy.world.Myth;
import net.minecraft.client.Minecraft;
import net.minecraft.world.entity.Entity;

import java.util.HashMap;
import java.util.Map;

/** Who everybody is, as far as this player's game knows. */
public final class ClientGods {
    private static final Map<Integer, SyncMsg> ALL = new HashMap<>();
    private static boolean asked;
    /** Somebody being tried on in the menu. */
    static God trying;
    static boolean dressing;

    public static void sync(SyncMsg m) {
        ALL.put(m.who(), m);
        Minecraft mc = Minecraft.getInstance();
        if (mc.player != null && m.who() == mc.player.getId() && m.mode() == Myth.UNSAID && !asked && mc.screen == null) {
            asked = true;
            mc.setScreen(new WorldScreen());
        }
    }

    static void clear() {
        ALL.clear();
        asked = false;
        trying = null;
    }

    public static SyncMsg of(Entity e) {
        return e == null ? null : ALL.get(e.getId());
    }

    public static SyncMsg own() {
        return of(Minecraft.getInstance().player);
    }

    /** Which god they are now, or null. */
    public static God god(Entity e) {
        if (dressing && e == Minecraft.getInstance().player) {
            return trying;
        }
        SyncMsg m = of(e);
        return m == null ? null : God.of(m.god());
    }

    public static boolean is(Entity e, int flag) {
        SyncMsg m = of(e);
        return m != null && (m.flags() & flag) != 0;
    }

    static boolean flying(Entity e) {
        return god(e) != null && is(e, Divine.FLYING);
    }

    static void ask(int what, int value) {
        Net.CHANNEL.sendToServer(new AskMsg(what, value));
    }

    private ClientGods() {
    }
}
