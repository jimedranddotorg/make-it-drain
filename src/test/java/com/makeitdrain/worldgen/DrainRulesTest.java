package com.makeitdrain.worldgen;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import org.junit.jupiter.api.Test;

final class DrainRulesTest {

    @Test
    void matchesWordBoundedDamIdentifiers() {
        assertTrue(DrainRules.isDamIdentifier("dam"));
        assertTrue(DrainRules.isDamIdentifier("dams"));
        assertTrue(DrainRules.isDamIdentifier("modid:beaver_dam"));
        assertTrue(DrainRules.isDamIdentifier("Single[Left[some_mod:structures/river-dam-01]]"));
        assertTrue(DrainRules.isDamIdentifier("HYDRO_DAMS_LARGE"));

        assertFalse(DrainRules.isDamIdentifier(null));
        assertFalse(DrainRules.isDamIdentifier(""));
        assertFalse(DrainRules.isDamIdentifier("damage_room"));
        assertFalse(DrainRules.isDamIdentifier("madam_house"));
        assertFalse(DrainRules.isDamIdentifier("amsterdam_canal"));
    }

    @Test
    void preservesVillageFarmsFishersWellsFountainsAndAnyDam() {
        assertTrue(DrainRules.isPreservedWaterPiece(true, "Single[Left[minecraft:village/plains/houses/plains_small_farm_1]]"));
        assertTrue(DrainRules.isPreservedWaterPiece(true, "Single[Left[minecraft:village/taiga/houses/taiga_fisher_cottage_1]]"));
        assertTrue(DrainRules.isPreservedWaterPiece(true, "Single[Left[minecraft:village/plains/town_centers/plains_fountain_01]]"));
        assertTrue(DrainRules.isPreservedWaterPiece(true, "Single[Left[minecraft:village/desert/town_centers/desert_well_01]]"));
        assertTrue(DrainRules.isPreservedWaterPiece(true, "minecraft:village/snowy/wells/snowy_wells_1"));
        assertTrue(DrainRules.isPreservedWaterPiece(false, "modid:structures/beaver_dam"));

        assertFalse(DrainRules.isPreservedWaterPiece(true, "Single[Left[minecraft:village/plains/houses/plains_dweller_house]]"));
        assertFalse(DrainRules.isPreservedWaterPiece(true, "Single[Left[minecraft:village/plains/houses/farewell_gate]]"));
        assertFalse(DrainRules.isPreservedWaterPiece(true, "Single[Left[minecraft:village/snowy/houses/snowy_small_house_1]]"));
        assertFalse(DrainRules.isPreservedWaterPiece(false, "Single[Left[minecraft:village/plains/houses/plains_small_farm_1]]"));
        assertFalse(DrainRules.isPreservedWaterPiece(false, "minecraft:desert_well"));
    }

    @Test
    void classifiesGravelByDimensionAndElevation() {
        assertEquals(DrainRules.GravelReplacement.NETHERRACK, DrainRules.classifyGravelReplacement(true, -10));
        assertEquals(DrainRules.GravelReplacement.NETHERRACK, DrainRules.classifyGravelReplacement(true, 64));
        assertEquals(DrainRules.GravelReplacement.DEEPSLATE, DrainRules.classifyGravelReplacement(false, -1));
        assertEquals(DrainRules.GravelReplacement.DEEPSLATE, DrainRules.classifyGravelReplacement(false, -64));
        assertEquals(DrainRules.GravelReplacement.STONE, DrainRules.classifyGravelReplacement(false, 0));
        assertEquals(DrainRules.GravelReplacement.STONE, DrainRules.classifyGravelReplacement(false, 64));
    }

    @Test
    void suppressesOnlyWorldgenAndNaturalGuardianSpawns() {
        assertTrue(DrainRules.isSuppressedSpawnTypeName("NATURAL"));
        assertTrue(DrainRules.isSuppressedSpawnTypeName("CHUNK_GENERATION"));
        assertTrue(DrainRules.isSuppressedSpawnTypeName("STRUCTURE"));

        assertFalse(DrainRules.isSuppressedSpawnTypeName("SPAWN_EGG"));
        assertFalse(DrainRules.isSuppressedSpawnTypeName("COMMAND"));
        assertFalse(DrainRules.isSuppressedSpawnTypeName("DISPENSER"));
        assertFalse(DrainRules.isSuppressedSpawnTypeName("SPAWNER"));
        assertFalse(DrainRules.isSuppressedSpawnTypeName(null));
    }
}
