# Theomachy: War of the Gods

A mod for Minecraft Java 1.20.1 with Forge. Be any of seventy-one Greek gods, in your own skin and their robes.

- **The Olympians and their kin:** Zeus, Poseidon, Hades, Hera, Demeter, Athena, Apollo, Artemis, Ares, Aphrodite, Hephaestus,
  Hermes, Dionysus and Hestia
- **The older gods:** Nyx, Chronos, Hecate, Thanatos, Typhon, Gaia, Ouranos, Tartarus, Helios and Aeolus
- **The younger ones:** Persephone, Eros, Nike, Nemesis, Eris, Hypnos, Pan, Selene, Boreas, Iris and Tyche
- **The Titans:** Kronos, Atlas, Prometheus, Hyperion and Oceanus. They can grow to Titan size.
- **The nearly forgotten:** Heracles, the Furies, the Fates, Phobos and Deimos, Erebus, Triton, Morpheus, Charon, Styx, the Three Winds
  (Zephyrus, Notus and Eurus) and Asclepius
- **The hard to put a face to:** Proteus, Ananke, Geras, Circe, Enyo, Themis, Mnemosyne, Eos, Plutus, and Kratos with his sister Bia
- **New in 1.5.0:** the Muses, Aristaeus, Epimetheus, Astraeus, Kairos, Limos, Momus, Harmonia, Pheme and Perses. Perses can grow to Titan size too.

## What you need

Put these in your `mods` folder, all for Forge 1.20.1:

- The theomachy jar (under Releases on this repository's page)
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
| H | Titan size, and back again (Kronos, Atlas, Prometheus, Hyperion, Oceanus and Perses only) |
| Jump twice | Fly, or stop flying |

All keys can be changed in Options > Controls > Theomachy.

A few powers do more than one thing:

- Hecate's crossroads: crouch as you cast to mark a place, cast normally to go back to it
- Helios' chariot: crouch to get off
- Chronos' Turn It Back: puts back what the gods' powers have broken within 72 blocks of you
- Apollo's Paean: monsters near you stop and listen for as long as you play
- Eros' golden arrow: whoever it hits fights for you for two minutes and can't hurt you. It doesn't hurt them. Only Titans resist it
- Eros' arrow of lead: for fifteen seconds every mob nearby attacks whoever it hit, then the next one, until one is left. None of them go for you meanwhile
- Pan's pipes: every mob near you walks to where you look for ten seconds, even off a cliff. Only Titans resist it
- Hypnos: whoever is asleep is hurt three times as much
- Powers you use twice: Heracles' Wrestle and the Winds' Kites (use it again to throw them), Morpheus' Horn and Ivory (the second
  door), Charon's Lantern (let the souls out) and Triton's Horses of the Sea (get off)
- And from 1.4.0: Proteus' Somebody Else (do what that creature does, as often as you like for twenty seconds), Plutus' Solid Gold
  (break them open) and Bia's Hand (throw them)
- And from 1.5.0: Kairos' Perfect Timing (when the ring closes), Pheme's Reports of My Death (sit up) and Perses' Rubble (throw
  all the rocks)
- Kairos' Razor's Edge: use it the moment it's ready and each cut is stronger than the last. Miss the moment and it starts again
- Kairos' Nick of Time: use it just before something hits you, arrows too. If nothing does, nothing happens
- Kairos' An Opening: your sword counts as well, not only his powers
- Harmonia's All Together Now: hurt one of them any way you like, and the rest feel seven tenths of it
- Harmonia's Necklace: when whoever wears it dies, somebody nearby puts it on
- Momus' Make Fools of Them: they can try to hit you, or anybody. It lands on them instead
- Epimetheus' Hope: the less health you have, the more it heals you and the harder you hit
- Aristaeus: his bees go for whoever has honey on them first, and sting them harder
- Proteus: while he's another shape the camera steps back so that you can see it, and then returns
- Proteus' Somebody Else: monsters take you for one of their own and leave you alone
- Circe's animals turn back into who they were after eighteen seconds, or twenty-five from the cauldron, unless they're killed first
- Themis' The Law: a different law each time: nobody may move, nobody may stand still, or keep away from each other
- Geras: every blow makes them twenty years older. At eighty there's nothing left but dust
- Mnemosyne's By Heart: be another god, use a power, become Mnemosyne, and you can use it again
- Mnemosyne's Once More: ultimates don't repeat
- Plutus' What the Earth Owes: brings up every ore within twenty blocks. Buried in It leaves the gold behind for you
- Styx' Achilles: nothing hurts you except from behind
- Styx' Sworn: mobs can still try to hit you. Whoever does is struck down, and the blow doesn't land
- Asclepius' Get Up: brings back what has died within 48 blocks in the last minute and a half, to fight for you for a minute
- Asclepius' Cure: turns zombie villagers back into villagers
- Morpheus' Maze and Dreamland put the ground back as it was when they're over
- Kronos: Cough It Up throws out whoever you swallowed with Swallow Whole
- Selene's Phases: new moon, half moon and full moon, one after another each time you cast it
- Selene's Moonbeam and Eclipse, and Prometheus' Gift of Fire: they go where you look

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
