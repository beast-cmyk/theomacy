package com.theomachy.god;

/** Which powers each god has. */
public final class Powers {
    private static final Power[][] ALL = { PowersOne.ZEUS, PowersOne.POSEIDON, PowersOne.HADES, PowersOne.HERA, PowersOne.DEMETER, PowersTwo.ATHENA, PowersTwo.APOLLO, PowersTwo.ARTEMIS, PowersTwo.ARES, PowersTwo.APHRODITE,
        PowersThree.HEPHAESTUS, PowersThree.HERMES, PowersThree.DIONYSUS, PowersThree.HESTIA, PowersFour.NYX, PowersFour.CHRONOS, PowersFour.HECATE,
        PowersFour.THANATOS, PowersFour.TYPHON, PowersFive.GAIA, PowersFive.OURANOS, PowersFive.TARTARUS, PowersFive.HELIOS, PowersFive.AEOLUS };

    public static Power[] of(God g) {
        return ALL[g.ordinal()];
    }

    private Powers() {
    }
}
