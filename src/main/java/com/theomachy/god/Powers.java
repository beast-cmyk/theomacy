package com.theomachy.god;

/** Which powers each god has. */
public final class Powers {
    private static final Power[][] ALL = { PowersOne.ZEUS, PowersOne.POSEIDON, PowersOne.HADES, PowersOne.HERA, PowersOne.DEMETER, PowersTwo.ATHENA, PowersTwo.APOLLO, PowersTwo.ARTEMIS, PowersTwo.ARES, PowersTwo.APHRODITE,
        PowersThree.HEPHAESTUS, PowersThree.HERMES, PowersThree.DIONYSUS, PowersThree.HESTIA, PowersFour.NYX, PowersFour.CHRONOS, PowersFour.HECATE,
        PowersFour.THANATOS, PowersFour.TYPHON, PowersFive.GAIA, PowersFive.OURANOS, PowersFive.TARTARUS, PowersFive.HELIOS, PowersFive.AEOLUS,
        PowersSix.PERSEPHONE, PowersSix.EROS, PowersSix.NIKE, PowersSix.NEMESIS, PowersSix.ERIS, PowersSeven.HYPNOS, PowersSeven.PAN, PowersSeven.SELENE, PowersSeven.BOREAS, PowersSeven.IRIS, PowersSeven.TYCHE,
        PowersEight.KRONOS, PowersEight.ATLAS, PowersEight.PROMETHEUS, PowersEight.HYPERION, PowersEight.OCEANUS,
        PowersNine.HERACLES, PowersNine.FURIES, PowersNine.FATES, PowersNine.PHOBOS, PowersTen.EREBUS, PowersTen.TRITON, PowersTen.MORPHEUS, PowersEleven.CHARON, PowersEleven.STYX, PowersEleven.WINDS, PowersEleven.ASCLEPIUS,
        PowersTwelve.PROTEUS, PowersTwelve.ANANKE, PowersTwelve.GERAS, PowersThirteen.CIRCE, PowersThirteen.ENYO, PowersThirteen.THEMIS,
        PowersFourteen.MNEMOSYNE, PowersFourteen.EOS, PowersFourteen.PLUTUS, PowersFourteen.KRATOS,
        PowersFifteen.MUSES, PowersFifteen.ARISTAEUS, PowersFifteen.EPIMETHEUS, PowersSixteen.ASTRAEUS, PowersSixteen.KAIROS, PowersSixteen.LIMOS, PowersSixteen.MOMUS,
        PowersSeventeen.HARMONIA, PowersSeventeen.PHEME, PowersSeventeen.PERSES };

    public static Power[] of(God g) {
        return ALL[g.ordinal()];
    }

    /** The world has been closed: nobody remembers anything. */
    public static void clear() {
        PowersFifteen.clear();
        PowersSixteen.clear();
        PowersSeventeen.clear();
    }

    private Powers() {
    }
}
