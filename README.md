# Theomachy: War of the Gods

A mod for Minecraft Java 1.20.1 with Forge. Be any of twenty-four Greek gods, in your own skin and their robes.

The Olympians and their kin: Zeus, Hades, Poseidon and the rest. New in 1.1.0, the older gods: Nyx, Chronos, Hecate, Thanatos,
Typhon, Gaia, Ouranos, Tartarus, Helios and Aeolus.

## What you need

Put these in your `mods` folder, all for Forge 1.20.1:

- The theomachy jar (on this repository's `jar` branch once it has built)
- GeckoLib
- Player Animator
- bendy-lib (optional: with it, elbows and knees bend)

## Playing

The first time you open a world it asks what kind of world you want: the vanilla world with powers, or a world of myth with
monsters, Titans, temples, Olympus and the Underworld. You can change that later in the god menu.

| Key | What it does |
| --- | --- |
| G | God menu: change god, go to Olympus or the Underworld, change the kind of world |
| R, Z, V, B | Your god's first four powers |
| N | The ultimate |
| Jump twice | Fly, or stop flying |

All keys can be changed in Options > Controls > Theomachy.

A few powers do more than one thing:

- Hecate's crossroads: crouch as you cast to mark a place, cast normally to go back to it
- Helios' chariot: crouch to get off
- Chronos' Turn It Back: puts back what the gods' powers have broken around you

Powers use ichor, the gold bar, which fills up again by itself. Faith makes you stronger: you get it from killing monsters
and Titans and from the people at your temples.

## Commands (cheats have to be on)

- `/theomachy god zeus` - become a god
- `/theomachy world myth` or `vanilla` - change the kind of world
- `/theomachy titan kronos`, `atlas` or `hyperion` - let a Titan loose now
- `/theomachy temple` - put up a temple in front of you
- `/theomachy faith` - give yourself faith

## Settings

`config/theomachy-common.toml`: whether powers break the world, how hard they hit, how fast they come back, whether they cost
anything, how many monsters there are, how often Titans come and how far apart temples are.

## Building it yourself

`gradle build` with Java 17 and Gradle 8.8. The jar ends up in `build/libs`.

Credits are in `src/main/resources/theomachy_credits.txt`.
