package com.theomachy.god;

import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.MutableComponent;
import net.minecraft.network.chat.Style;
import net.minecraft.network.chat.TextColor;

import java.util.Locale;

/** Everyone you can be. The two colours are the ones their costume, their effects and their part of the menu are made in. */
public enum God {
    ZEUS(0xF2CE72, 0x8FD0FF), POSEIDON(0x2F9FC4, 0xA8F0F4), HADES(0x5B4A86, 0x46F0C8), HERA(0x1F8A7A, 0xF0C95A), DEMETER(0x7FA83A, 0xF0D27A), ATHENA(0xC9D3DC, 0xF4D98A), APOLLO(0xFFC53D, 0xFFF1B8),
    ARTEMIS(0x9DB8E8, 0xE8F2FF), ARES(0xC4281F, 0xFF8A3C), APHRODITE(0xF48FB4, 0xFFE0EC), HEPHAESTUS(0xE0662A, 0xFFC45A), HERMES(0xE8B45A, 0xBFF0FF), DIONYSUS(0x8E3FA8, 0xD9A8F0), HESTIA(0xF08A3A, 0xFFE09A),
    // the ones who were here before Olympus, or who never cared for it. New ones go at the end: worlds remember gods by number
    NYX(0x3E3486, 0xD0C4FF), CHRONOS(0x2F8A7C, 0x9FF0DC), HECATE(0x7A2FA0, 0x8CFF9A), THANATOS(0x4A5260, 0xC8E4F4), TYPHON(0x5E7A34, 0xFFA04A), GAIA(0x8A6A44, 0xC8E07A), OURANOS(0x3A5AC8, 0xDCE8FF),
    TARTARUS(0x7A1A1E, 0xFF7A5A), HELIOS(0xFF9A1E, 0xFFE9A0), AEOLUS(0x6AA8B8, 0xE4F8FF),
    // the younger ones
    PERSEPHONE(0xA83A6A, 0xFFC0D8), EROS(0xE05A7A, 0xFFD9A0), NIKE(0xD8A83A, 0xFFF4C8), NEMESIS(0x5A6A8A, 0xDCE6F4), ERIS(0x8A2A5A, 0xFFD04A), HYPNOS(0x6A5AA0, 0xE0D4FF), PAN(0x5E7A3A, 0xD4E88A), SELENE(0x7A94C8, 0xF0F6FF),
    BOREAS(0x5AA0C8, 0xE8FAFF), IRIS(0xB05AC8, 0xFFF0FA), TYCHE(0x3A9A5A, 0xFFE27A),
    // and the Titans themselves
    KRONOS(0xA8842A, 0xFFE08A), ATLAS(0x6A7486, 0xCFE0F4), PROMETHEUS(0xD0582A, 0xFFC27A), HYPERION(0xE8C24A, 0xFFFBE0), OCEANUS(0x1E7A94, 0x9AF0E4),
    // those who were nearly forgotten
    HERACLES(0xB0702A, 0xFFD890), FURIES(0x7A1E2A, 0xFF9A6A), FATES(0xB8A888, 0xFFF0C8), PHOBOS(0x5A2A2A, 0xFF6A3A), EREBUS(0x2A2038, 0xA88AF0), TRITON(0x1F8A8A, 0xB0FFF0), MORPHEUS(0x7A6AC0, 0xFFD8F4),
    CHARON(0x3E5A58, 0x9AF0C8), STYX(0x26324A, 0x9AB0E8), WINDS(0x7AAE9A, 0xF0FFE8), ASCLEPIUS(0x4A9A6A, 0xD0FFC8),
    // and those who were hard to put a face to
    PROTEUS(0x2A8C88, 0xB8FFE8), ANANKE(0x8A5AA8, 0xFFDCA8), GERAS(0x8A8272, 0xEAE0C8), CIRCE(0x9A3A6E, 0xD8FF8A), ENYO(0xA83418, 0xFFB45A), THEMIS(0xC8B078, 0xFFF6DC), MNEMOSYNE(0x5A78B0, 0xE4ECFF),
    EOS(0xF0889A, 0xFFE2C4), PLUTUS(0xC89A1A, 0xFFEFA0), KRATOS(0x7A5248, 0xFFC4A0),
    // and those hardly anybody remembers
    MUSES(0xB84A7E, 0xFFE4B8), ARISTAEUS(0xC8861A, 0xFFDC6A), EPIMETHEUS(0x5E4A74, 0xD0B4F0), ASTRAEUS(0x2C3C84, 0xC4DAFF), KAIROS(0x1E7E70, 0xDCFFD0), LIMOS(0x6E6844, 0xDCE09C), MOMUS(0xD8541E, 0xA0FFD0),
    HARMONIA(0x4A98A4, 0xF6E2FF), PHEME(0x8E7AA8, 0xFFF0DC), PERSES(0x7A221A, 0xFF8A4E);

    public static final God[] ALL = values();
    public final int main, light;

    God(int main, int light) {
        this.main = main;
        this.light = light;
    }

    /** The ones who can stand as tall as a house. */
    public boolean titan() {
        return ordinal() >= KRONOS.ordinal() && ordinal() <= OCEANUS.ordinal() || this == PERSES;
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
