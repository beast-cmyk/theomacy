package com.theomachy.client;

import com.mojang.blaze3d.platform.InputConstants;
import com.theomachy.Theomachy;
import com.theomachy.god.God;
import com.theomachy.net.AskMsg;
import net.minecraft.client.KeyMapping;
import net.minecraft.client.Minecraft;
import net.minecraft.client.player.AbstractClientPlayer;
import net.minecraft.network.chat.Component;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.client.event.ClientPlayerNetworkEvent;
import net.minecraftforge.client.event.RegisterKeyMappingsEvent;
import net.minecraftforge.client.settings.KeyConflictContext;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;
import org.lwjgl.glfw.GLFW;

/** The keys, and what this player's own game does every tick. */
@Mod.EventBusSubscriber(modid = Theomachy.ID, value = Dist.CLIENT)
public final class Keys {
    static final KeyMapping MENU = key("menu", GLFW.GLFW_KEY_G);
    static final KeyMapping[] POWERS = { key("power0", GLFW.GLFW_KEY_R), key("power1", GLFW.GLFW_KEY_Z), key("power2", GLFW.GLFW_KEY_V), key("power3", GLFW.GLFW_KEY_B), key("power4", GLFW.GLFW_KEY_N) };
    static final KeyMapping GROW = key("grow", GLFW.GLFW_KEY_H);
    /** A power chosen in the menu, used as soon as the menu is shut. */
    static int next = -1;
    private static int hint;

    private static KeyMapping key(String name, int code) {
        return new KeyMapping("key.theomachy." + name, KeyConflictContext.IN_GAME, InputConstants.Type.KEYSYM, code, "key.categories.theomachy");
    }

    static void register(RegisterKeyMappingsEvent e) {
        e.register(MENU);
        e.register(GROW);
        for (KeyMapping k : POWERS) {
            e.register(k);
        }
    }

    @SubscribeEvent
    public static void tick(TickEvent.ClientTickEvent e) {
        Minecraft mc = Minecraft.getInstance();
        if (e.phase != TickEvent.Phase.END || mc.player == null || mc.level == null) {
            return;
        }
        Smalls.tick();
        Guises.tick();
        while (MENU.consumeClick()) {
            if (mc.screen == null) {
                mc.setScreen(new GodScreen());
            }
        }
        for (int i = 0; i < POWERS.length; i++) {
            while (POWERS[i].consumeClick()) {
                use(i);
            }
        }
        while (GROW.consumeClick()) {
            God g = ClientGods.god(mc.player);
            if (g != null && g.titan()) {
                ClientGods.ask(AskMsg.GROW, 0);
            }
        }
        if (next >= 0 && mc.screen == null) {
            use(next);
            next = -1;
        }
        if (mc.isPaused()) {
            return;
        }
        God own = ClientGods.god(mc.player);
        if (own == null && mc.screen == null && ClientGods.own() != null && ++hint == 100) {
            mc.player.displayClientMessage(Component.translatable("theomachy.hint", MENU.getTranslatedKeyMessage()), true);
        }
        for (AbstractClientPlayer p : mc.level.players()) {
            if (ClientGods.god(p) != null) {
                // so that there's a body to move when they start to fly
                PlayerClips.of(p);
                PlayerClips.trails(p);
            }
            PlayerClips.step(p);
            Giants.tick(p);
            God g = ClientGods.god(p);
            Cloth.tick(p, g == null ? null : Cloth.of(g));
        }
    }

    static void use(int slot) {
        if (ClientGods.god(Minecraft.getInstance().player) != null) {
            ClientGods.ask(AskMsg.POWER, slot);
        }
    }

    @SubscribeEvent
    public static void out(ClientPlayerNetworkEvent.LoggingOut e) {
        ClientGods.clear();
        Giants.clear();
        hint = 0;
        next = -1;
    }

    private Keys() {
    }
}
