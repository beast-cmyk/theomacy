package com.theomachy.god;

import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.MutableComponent;
import net.minecraft.network.chat.Style;
import net.minecraft.network.chat.TextColor;

import java.util.Locale;

/** Everyone you can be. The two colours are the ones their costume, their effects and their part of the menu are made in. */
public enum God {
    ZEUS(0xF2CE72, 0x8FD0FF), POSEIDON(0x2F9FC4, 0xA8F0F4), HADES(0x5B4A86, 0x46F0C8), HERA(0x1F8A7A, 0xF0C95A), DEMETER(0x7FA83A, 0xF0D27A), ATHENA(0xC9D3DC, 0xF4D98A), APOLLO(0xFFC53D, 0xFFF1B8),
    ARTEMIS(0x9DB8E8, 0xE8F2FF), ARES(0xC4281F, 0xFF8A3C), APHRODITE(0xF48FB4, 0xFFE0EC), HEPHAESTUS(0xE0662A, 0xFFC45A), HERMES(0xE8B45A, 0xBFF0FF), DIONYSUS(0x8E3FA8, 0xD9A8F0), HESTIA(0xF08A3A, 0xFFE09A);

    public static final God[] ALL = values();
    public final int main, light;

    God(int main, int light) {
        this.main = main;
        this.light = light;
    }

    public String id() {
        return name().toLowerCase(Locale.ROOT);
    }

    public MutableComponent title() {
        return Component.translatable("god.theomachy." + id()).setStyle(Style.EMPTY.withColor(TextColor.fromRgb(this.light)));
    }

    public MutableComponent about() {
        return Component.translatable("god.theomachy." + id() + ".about");
    }

    public MutableComponent power(int slot) {
        return Component.translatable("power.theomachy." + id() + "." + slot);
    }

    public MutableComponent powerAbout(int slot) {
        return Component.translatable("power.theomachy." + id() + "." + slot + ".about");
    }

    /** The god with this number, or null for a mortal. */
    public static God of(int i) {
        return i < 0 || i >= ALL.length ? null : ALL[i];
    }

    public static God named(String id) {
        for (God g : ALL) {
            if (g.id().equals(id)) {
                return g;
            }
        }
        return null;
    }
}
