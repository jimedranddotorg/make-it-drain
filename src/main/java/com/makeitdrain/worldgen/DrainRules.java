package com.makeitdrain.worldgen;

import java.util.Locale;
import java.util.regex.Pattern;
//? if >=1.21.2 {
/*import net.minecraft.world.entity.EntitySpawnReason;*/
//?} else {
import net.minecraft.world.entity.MobSpawnType;
//?}

public final class DrainRules {
    private static final Pattern DAM_IDENTIFIER_PATTERN = Pattern.compile("(?:^|[^a-z0-9])dams?(?:[^a-z0-9]|$)");
    private static final Pattern WELL_IDENTIFIER_PATTERN = Pattern.compile("(?:^|[^a-z0-9])wells?(?:[^a-z0-9]|$)");

    public enum GravelReplacement {
        NETHERRACK,
        DEEPSLATE,
        STONE
    }

    private DrainRules() {
    }

    public static boolean isDamIdentifier(String identifier) {
        if (identifier == null || identifier.isEmpty()) {
            return false;
        }
        return DAM_IDENTIFIER_PATTERN.matcher(identifier.toLowerCase(Locale.ROOT)).find();
    }

    public static boolean isPreservedVillageWaterPiece(String pieceIdentifier) {
        if (pieceIdentifier == null || pieceIdentifier.isEmpty()) {
            return false;
        }
        String normalized = pieceIdentifier.toLowerCase(Locale.ROOT);
        return normalized.contains("farm")
            || normalized.contains("fisher")
            || normalized.contains("fountain")
            || WELL_IDENTIFIER_PATTERN.matcher(normalized).find();
    }

    public static boolean isPreservedWaterPiece(boolean isVillage, String pieceIdentifier) {
        return isDamIdentifier(pieceIdentifier) || (isVillage && isPreservedVillageWaterPiece(pieceIdentifier));
    }

    //? if >=1.21.2 {
    /*public static boolean isSuppressedSpawnType(EntitySpawnReason spawnType) {
        return spawnType != null && isSuppressedSpawnTypeName(spawnType.name());
    }*/
    //?} else {
    public static boolean isSuppressedSpawnType(MobSpawnType spawnType) {
        return spawnType != null && isSuppressedSpawnTypeName(spawnType.name());
    }
    //?}

    public static boolean isSuppressedSpawnTypeName(String spawnTypeName) {
        return "NATURAL".equals(spawnTypeName)
            || "CHUNK_GENERATION".equals(spawnTypeName)
            || "STRUCTURE".equals(spawnTypeName);
    }

    public static GravelReplacement classifyGravelReplacement(boolean isNether, int worldY) {
        if (isNether) {
            return GravelReplacement.NETHERRACK;
        }
        return worldY < 0 ? GravelReplacement.DEEPSLATE : GravelReplacement.STONE;
    }
}
