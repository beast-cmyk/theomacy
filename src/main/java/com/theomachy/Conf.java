package com.theomachy;

import net.minecraftforge.common.ForgeConfigSpec;

public final class Conf {
    public static final ForgeConfigSpec SPEC;
    public static final ForgeConfigSpec.BooleanValue RUIN, FREE;
    public static final ForgeConfigSpec.DoubleValue POWER, WAIT, ICHOR, MONSTERS;
    public static final ForgeConfigSpec.IntValue TITAN_DAYS, TEMPLES;

    static {
        ForgeConfigSpec.Builder b = new ForgeConfigSpec.Builder();
        b.comment("The gods").push("gods");
        RUIN = b.comment("Powers break, burn and flood the world (also needs the mobGriefing game rule)").define("ruin", true);
        FREE = b.comment("Powers cost no ichor").define("freePowers", false);
        POWER = b.comment("How hard powers hit").defineInRange("power", 1.0, 0.1, 10.0);
        WAIT = b.comment("How long before a power can be used again (0 is hardly at all)").defineInRange("cooldown", 1.0, 0.0, 10.0);
        ICHOR = b.comment("How fast ichor comes back").defineInRange("ichor", 1.0, 0.1, 20.0);
        b.pop();
        b.comment("The world of myth, when you've chosen it").push("myth");
        MONSTERS = b.comment("How many monsters there are (0 is none)").defineInRange("monsters", 1.0, 0.0, 5.0);
        TITAN_DAYS = b.comment("Days between Titans breaking loose").defineInRange("titanDays", 5, 1, 1000);
        TEMPLES = b.comment("How far apart temples are, in chunks").defineInRange("templeSpacing", 22, 12, 200);
        b.pop();
        SPEC = b.build();
    }

    private Conf() {
    }
}
