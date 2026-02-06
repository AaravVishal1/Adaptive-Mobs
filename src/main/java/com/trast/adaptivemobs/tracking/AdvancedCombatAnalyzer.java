package com.trast.adaptivemobs.tracking;

import net.minecraft.entity.LivingEntity;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.item.*;
import net.minecraft.server.network.ServerPlayerEntity;
import net.minecraft.util.math.Vec3d;

import java.util.*;

public class AdvancedCombatAnalyzer {

    private final Map<UUID, CombatSession> activeSessions = new HashMap<>();

    public void startCombatSession(ServerPlayerEntity player, LivingEntity target) {
        UUID playerId = player.getUuid();

        if (!activeSessions.containsKey(playerId)) {
            activeSessions.put(playerId, new CombatSession(playerId, target.getUuid()));
        }
    }

    public void endCombatSession(ServerPlayerEntity player) {
        CombatSession session = activeSessions.remove(player.getUuid());
        if (session != null) {
            session.finalize();
        }
    }

    public CombatSession getSession(UUID playerId) {
        return activeSessions.get(playerId);
    }

    public void recordWeaponUsed(ServerPlayerEntity player, ItemStack weapon) {
        CombatSession session = activeSessions.get(player.getUuid());
        if (session != null) {
            session.recordWeapon(weapon);
        }
    }

    public void recordSprintAttack(ServerPlayerEntity player) {
        CombatSession session = activeSessions.get(player.getUuid());
        if (session != null) {
            session.sprintAttacks++;
        }
    }

    public void recordSneakAttack(ServerPlayerEntity player) {
        CombatSession session = activeSessions.get(player.getUuid());
        if (session != null) {
            session.sneakAttacks++;
        }
    }

    public void recordBlockPlacement(ServerPlayerEntity player, Vec3d position) {
        CombatSession session = activeSessions.get(player.getUuid());
        if (session != null) {
            session.blocksPlaced++;
            session.lastBlockPosition = position;

            if (session.towerStartY == 0) {
                session.towerStartY = position.y;
            } else if (position.y > session.towerStartY) {
                session.towerHeight = Math.max(session.towerHeight, (int) (position.y - session.towerStartY));
            }
        }
    }

    public void recordHealthChange(ServerPlayerEntity player, float oldHealth, float newHealth) {
        CombatSession session = activeSessions.get(player.getUuid());
        if (session != null) {
            if (newHealth < oldHealth) {
                session.damageTaken += (oldHealth - newHealth);
            } else {
                session.healthRegenerated += (newHealth - oldHealth);
            }
        }
    }

    public WeaponPreference analyzeWeaponPreference(ServerPlayerEntity player) {
        CombatSession session = activeSessions.get(player.getUuid());
        if (session == null || session.weaponUsage.isEmpty()) {
            return WeaponPreference.UNKNOWN;
        }

        int swordCount = 0;
        int axeCount = 0;
        int bowCount = 0;
        int crossbowCount = 0;
        int tridentCount = 0;

        for (Map.Entry<Item, Integer> entry : session.weaponUsage.entrySet()) {
            Item item = entry.getKey();
            int count = entry.getValue();

            if (item instanceof SwordItem) swordCount += count;
            else if (item instanceof AxeItem) axeCount += count;
            else if (item instanceof BowItem) bowCount += count;
            else if (item instanceof CrossbowItem) crossbowCount += count;
            else if (item instanceof TridentItem) tridentCount += count;
        }

        int totalMelee = swordCount + axeCount;
        int totalRanged = bowCount + crossbowCount + tridentCount;

        if (totalMelee == 0 && totalRanged == 0) return WeaponPreference.UNKNOWN;

        if (swordCount > axeCount && swordCount > totalRanged) return WeaponPreference.SWORD;
        if (axeCount > swordCount && axeCount > totalRanged) return WeaponPreference.AXE;
        if (bowCount > crossbowCount && bowCount > totalMelee) return WeaponPreference.BOW;
        if (crossbowCount > bowCount && crossbowCount > totalMelee) return WeaponPreference.CROSSBOW;
        if (tridentCount > totalMelee) return WeaponPreference.TRIDENT;

        return totalMelee > totalRanged ? WeaponPreference.MELEE_GENERAL : WeaponPreference.RANGED_GENERAL;
    }

    public boolean isToweringPlayer(ServerPlayerEntity player) {
        CombatSession session = activeSessions.get(player.getUuid());
        return session != null && session.towerHeight >= 3;
    }

    public boolean isAggressivePlayer(ServerPlayerEntity player) {
        CombatSession session = activeSessions.get(player.getUuid());
        if (session == null) return false;

        int totalAttacks = session.getTotalAttacks();
        if (totalAttacks == 0) return false;

        double sprintRatio = (double) session.sprintAttacks / totalAttacks;
        return sprintRatio > 0.5;
    }

    public boolean isStealthPlayer(ServerPlayerEntity player) {
        CombatSession session = activeSessions.get(player.getUuid());
        if (session == null) return false;

        int totalAttacks = session.getTotalAttacks();
        if (totalAttacks == 0) return false;

        double sneakRatio = (double) session.sneakAttacks / totalAttacks;
        return sneakRatio > 0.3;
    }

    public void cleanup() {
        long now = System.currentTimeMillis();
        activeSessions.entrySet().removeIf(entry ->
                now - entry.getValue().startTime > 300000
        );
    }

    public enum WeaponPreference {
        SWORD,
        AXE,
        BOW,
        CROSSBOW,
        TRIDENT,
        MELEE_GENERAL,
        RANGED_GENERAL,
        UNKNOWN
    }

    public static class CombatSession {
        public final UUID playerId;
        public final UUID initialTargetId;
        public final long startTime;

        public final Map<Item, Integer> weaponUsage = new HashMap<>();
        public int sprintAttacks = 0;
        public int sneakAttacks = 0;
        public int blocksPlaced = 0;
        public double towerStartY = 0;
        public int towerHeight = 0;
        public Vec3d lastBlockPosition = null;
        public float damageTaken = 0;
        public float healthRegenerated = 0;

        public CombatSession(UUID playerId, UUID targetId) {
            this.playerId = playerId;
            this.initialTargetId = targetId;
            this.startTime = System.currentTimeMillis();
        }

        public void recordWeapon(ItemStack weapon) {
            if (weapon.isEmpty()) return;
            Item item = weapon.getItem();
            weaponUsage.merge(item, 1, Integer::sum);
        }

        public int getTotalAttacks() {
            return weaponUsage.values().stream().mapToInt(Integer::intValue).sum();
        }

        public void finalize() {
        }
    }
}
