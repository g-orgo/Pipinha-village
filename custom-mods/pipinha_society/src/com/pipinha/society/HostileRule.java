package com.pipinha.society;

import java.util.Set;

/** The decision itself, free of game classes so it can be tested outside the game. */
public final class HostileRule {

    /** Spawn types a player asks for on purpose. Every other type is blocked, including ones added by mods. */
    private static final Set<String> PLAYER_MADE = Set.of("SPAWN_EGG", "COMMAND", "BUCKET", "DISPENSER", "CONVERSION", "BREEDING");

    private HostileRule() {
    }

    /**
     * @param fresh     the mob is entering the world for the first time, so a player cannot have named it yet
     * @param spawnType null when the mob was created without finalizeSpawn (blocks, items, /summon with NBT)
     */
    public record Facts(String id, boolean monsterCategory, boolean enemy, boolean boss, boolean named, boolean leashed,
                        boolean owned, boolean raider, boolean converting, boolean ridden, boolean persistent,
                        boolean fresh, String spawnType) {
    }

    public static boolean blocked(Facts f) {
        if (!f.monsterCategory && !f.enemy) {
            return false;
        }
        if (f.boss || f.leashed || f.owned || f.raider || f.converting || f.ridden || f.id.startsWith("easy_npc:")) {
            return false;
        }
        // Structure files may carry named mobs: the name only counts when a player could have given it.
        if (f.named && !(f.fresh && f.spawnType != null)) {
            return false;
        }
        if (f.spawnType != null && PLAYER_MADE.contains(f.spawnType)) {
            return false;
        }
        // A villager bitten by a zombie joins like this: blocking it would delete the villager.
        if (f.fresh && f.spawnType == null && f.id.equals("minecraft:zombie_villager")) {
            return false;
        }
        // Persistent characters that are not Enemy (Youkai's Homecoming) stay. Persistent Enemy mobs do not:
        // every mob placed by a structure is persistent.
        return f.enemy || !f.persistent;
    }
}
