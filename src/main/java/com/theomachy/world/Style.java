package com.theomachy.world;

import com.theomachy.god.God;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;

/** What a god's temples are built of. */
record Style(Block wall, Block pillar, Block cap, Block step, Block stairs, Block roof, Block ridge, Block frieze, Block gold, Block floor, Block carpet, boolean soul) {
    static Style of(God g) {
        return switch (g) {
            case ZEUS -> marble(Blocks.CUT_COPPER_SLAB, Blocks.CUT_COPPER, Blocks.BLUE_TERRACOTTA, Blocks.LIGHT_BLUE_CARPET);
            case POSEIDON -> new Style(Blocks.PRISMARINE_BRICKS, Blocks.QUARTZ_PILLAR, Blocks.CHISELED_QUARTZ_BLOCK, Blocks.PRISMARINE_BRICKS, Blocks.PRISMARINE_BRICK_STAIRS, Blocks.DARK_PRISMARINE_SLAB, Blocks.DARK_PRISMARINE, Blocks.SEA_LANTERN, Blocks.GOLD_BLOCK, Blocks.PRISMARINE,
                    Blocks.CYAN_CARPET, false);
            case HADES -> new Style(Blocks.POLISHED_BLACKSTONE_BRICKS, Blocks.POLISHED_BASALT, Blocks.CHISELED_POLISHED_BLACKSTONE, Blocks.POLISHED_BLACKSTONE, Blocks.POLISHED_BLACKSTONE_STAIRS, Blocks.DEEPSLATE_TILE_SLAB, Blocks.DEEPSLATE_TILES, Blocks.CRYING_OBSIDIAN,
                    Blocks.GILDED_BLACKSTONE, Blocks.POLISHED_BLACKSTONE, Blocks.PURPLE_CARPET, true);
            case HERA -> marble(Blocks.OXIDIZED_CUT_COPPER_SLAB, Blocks.OXIDIZED_CUT_COPPER, Blocks.CYAN_TERRACOTTA, Blocks.CYAN_CARPET);
            case DEMETER -> new Style(Blocks.CUT_SANDSTONE, Blocks.QUARTZ_PILLAR, Blocks.CHISELED_SANDSTONE, Blocks.SMOOTH_SANDSTONE, Blocks.SMOOTH_SANDSTONE_STAIRS, Blocks.BRICK_SLAB, Blocks.BRICKS, Blocks.GREEN_TERRACOTTA, Blocks.HAY_BLOCK, Blocks.SMOOTH_SANDSTONE, Blocks.LIME_CARPET, false);
            case ATHENA -> marble(Blocks.SMOOTH_STONE_SLAB, Blocks.SMOOTH_STONE, Blocks.LIGHT_GRAY_TERRACOTTA, Blocks.LIGHT_GRAY_CARPET);
            case APOLLO -> marble(Blocks.SMOOTH_RED_SANDSTONE_SLAB, Blocks.SMOOTH_RED_SANDSTONE, Blocks.YELLOW_TERRACOTTA, Blocks.YELLOW_CARPET);
            case ARTEMIS -> new Style(Blocks.CALCITE, Blocks.STRIPPED_BIRCH_LOG, Blocks.CHISELED_QUARTZ_BLOCK, Blocks.QUARTZ_BRICKS, Blocks.QUARTZ_STAIRS, Blocks.WEATHERED_CUT_COPPER_SLAB, Blocks.WEATHERED_CUT_COPPER, Blocks.LIGHT_BLUE_TERRACOTTA, Blocks.IRON_BLOCK, Blocks.CALCITE,
                    Blocks.LIGHT_BLUE_CARPET, false);
            case ARES -> new Style(Blocks.RED_NETHER_BRICKS, Blocks.QUARTZ_PILLAR, Blocks.CHISELED_NETHER_BRICKS, Blocks.POLISHED_ANDESITE, Blocks.POLISHED_ANDESITE_STAIRS, Blocks.NETHER_BRICK_SLAB, Blocks.NETHER_BRICKS, Blocks.RED_TERRACOTTA, Blocks.GOLD_BLOCK, Blocks.POLISHED_ANDESITE,
                    Blocks.RED_CARPET, false);
            case APHRODITE -> marble(Blocks.CHERRY_SLAB, Blocks.CHERRY_PLANKS, Blocks.PINK_TERRACOTTA, Blocks.PINK_CARPET);
            case HEPHAESTUS -> new Style(Blocks.DEEPSLATE_BRICKS, Blocks.POLISHED_BASALT, Blocks.CHISELED_DEEPSLATE, Blocks.POLISHED_DEEPSLATE, Blocks.POLISHED_DEEPSLATE_STAIRS, Blocks.WAXED_EXPOSED_CUT_COPPER_SLAB, Blocks.WAXED_EXPOSED_CUT_COPPER, Blocks.MAGMA_BLOCK,
                    Blocks.COPPER_BLOCK, Blocks.POLISHED_DEEPSLATE, Blocks.ORANGE_CARPET, false);
            case HERMES -> marble(Blocks.BRICK_SLAB, Blocks.BRICKS, Blocks.ORANGE_TERRACOTTA, Blocks.ORANGE_CARPET);
            case DIONYSUS -> marble(Blocks.PURPUR_SLAB, Blocks.PURPUR_BLOCK, Blocks.PURPLE_TERRACOTTA, Blocks.PURPLE_CARPET);
            case HESTIA -> new Style(Blocks.SMOOTH_SANDSTONE, Blocks.QUARTZ_PILLAR, Blocks.CHISELED_SANDSTONE, Blocks.CUT_SANDSTONE, Blocks.SANDSTONE_STAIRS, Blocks.GRANITE_SLAB, Blocks.POLISHED_GRANITE, Blocks.ORANGE_TERRACOTTA, Blocks.GOLD_BLOCK, Blocks.SMOOTH_SANDSTONE,
                    Blocks.ORANGE_CARPET, false);
            case NYX -> new Style(Blocks.POLISHED_DEEPSLATE, Blocks.STRIPPED_WARPED_STEM, Blocks.CHISELED_DEEPSLATE, Blocks.POLISHED_DEEPSLATE, Blocks.POLISHED_DEEPSLATE_STAIRS, Blocks.DEEPSLATE_TILE_SLAB, Blocks.DEEPSLATE_TILES, Blocks.AMETHYST_BLOCK, Blocks.IRON_BLOCK,
                    Blocks.POLISHED_DEEPSLATE, Blocks.PURPLE_CARPET, true);
            case CHRONOS -> marble(Blocks.WAXED_EXPOSED_CUT_COPPER_SLAB, Blocks.WAXED_EXPOSED_CUT_COPPER, Blocks.CYAN_TERRACOTTA, Blocks.CYAN_CARPET);
            case HECATE -> new Style(Blocks.POLISHED_BLACKSTONE_BRICKS, Blocks.PURPUR_PILLAR, Blocks.CHISELED_POLISHED_BLACKSTONE, Blocks.POLISHED_BLACKSTONE, Blocks.POLISHED_BLACKSTONE_STAIRS, Blocks.PURPUR_SLAB, Blocks.PURPUR_BLOCK, Blocks.LIME_TERRACOTTA, Blocks.EMERALD_BLOCK,
                    Blocks.POLISHED_BLACKSTONE, Blocks.PURPLE_CARPET, true);
            case THANATOS -> new Style(Blocks.STONE_BRICKS, Blocks.POLISHED_BASALT, Blocks.CHISELED_STONE_BRICKS, Blocks.POLISHED_ANDESITE, Blocks.POLISHED_ANDESITE_STAIRS, Blocks.DEEPSLATE_TILE_SLAB, Blocks.DEEPSLATE_TILES, Blocks.GRAY_TERRACOTTA, Blocks.IRON_BLOCK, Blocks.POLISHED_ANDESITE,
                    Blocks.GRAY_CARPET, true);
            case TYPHON -> new Style(Blocks.MOSSY_STONE_BRICKS, Blocks.POLISHED_BASALT, Blocks.CHISELED_STONE_BRICKS, Blocks.MOSSY_COBBLESTONE, Blocks.MOSSY_STONE_BRICK_STAIRS, Blocks.OXIDIZED_CUT_COPPER_SLAB, Blocks.OXIDIZED_CUT_COPPER, Blocks.MAGMA_BLOCK, Blocks.COPPER_BLOCK,
                    Blocks.MOSSY_STONE_BRICKS, Blocks.GREEN_CARPET, false);
            case GAIA -> new Style(Blocks.MOSSY_STONE_BRICKS, Blocks.STRIPPED_OAK_LOG, Blocks.CHISELED_STONE_BRICKS, Blocks.STONE_BRICKS, Blocks.STONE_BRICK_STAIRS, Blocks.MOSSY_COBBLESTONE_SLAB, Blocks.MOSSY_COBBLESTONE, Blocks.GREEN_TERRACOTTA, Blocks.EMERALD_BLOCK, Blocks.PACKED_MUD,
                    Blocks.GREEN_CARPET, false);
            case OURANOS -> marble(Blocks.DARK_PRISMARINE_SLAB, Blocks.LAPIS_BLOCK, Blocks.BLUE_TERRACOTTA, Blocks.BLUE_CARPET);
            case TARTARUS -> new Style(Blocks.POLISHED_BLACKSTONE_BRICKS, Blocks.POLISHED_BASALT, Blocks.CHISELED_NETHER_BRICKS, Blocks.NETHER_BRICKS, Blocks.NETHER_BRICK_STAIRS, Blocks.NETHER_BRICK_SLAB, Blocks.CRACKED_NETHER_BRICKS, Blocks.MAGMA_BLOCK, Blocks.GILDED_BLACKSTONE,
                    Blocks.POLISHED_BLACKSTONE, Blocks.RED_CARPET, false);
            case HELIOS -> marble(Blocks.CUT_COPPER_SLAB, Blocks.GOLD_BLOCK, Blocks.ORANGE_TERRACOTTA, Blocks.YELLOW_CARPET);
            case AEOLUS -> marble(Blocks.WEATHERED_CUT_COPPER_SLAB, Blocks.WEATHERED_CUT_COPPER, Blocks.WHITE_TERRACOTTA, Blocks.WHITE_CARPET);
        };
    }

    private static Style marble(Block roof, Block ridge, Block frieze, Block carpet) {
        return new Style(Blocks.SMOOTH_QUARTZ, Blocks.QUARTZ_PILLAR, Blocks.CHISELED_QUARTZ_BLOCK, Blocks.SMOOTH_QUARTZ, Blocks.SMOOTH_QUARTZ_STAIRS, roof, ridge, frieze, Blocks.GOLD_BLOCK, Blocks.POLISHED_DIORITE, carpet, false);
    }
}
