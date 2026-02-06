package com.trast.adaptivemobs.tracking;

import com.trast.adaptivemobs.AdaptiveMobs;

import java.util.*;

public class PlayerCombatProfile {
    private final UUID playerUuid;
    private final Map<CombatAction, Double> actionWeights;
    private final Deque<CombatAction> recentActions;
    private final int maxHistorySize;

    private int totalActions;
    private long lastUpdateTime;

    private double meleeRatio;
    private double rangedRatio;
    private double shieldUsageRatio;
    private double jumpCritRatio;
    private double environmentalKillRatio;

    private MovementPattern dominantMovementPattern;

    public PlayerCombatProfile(UUID playerUuid) {
        this.playerUuid = playerUuid;
        this.actionWeights = new EnumMap<>(CombatAction.class);
        this.maxHistorySize = AdaptiveMobs.getConfig().getProfileHistorySize();
        this.recentActions = new ArrayDeque<>(maxHistorySize);
        this.totalActions = 0;
        this.lastUpdateTime = System.currentTimeMillis();
        this.dominantMovementPattern = MovementPattern.NEUTRAL;

        for (CombatAction action : CombatAction.values()) {
            actionWeights.put(action, 0.0);
        }
    }

    public void recordAction(CombatAction action) {
        double learningSpeed = AdaptiveMobs.getConfig().getLearningSpeed();

        if (recentActions.size() >= maxHistorySize) {
            CombatAction removed = recentActions.pollFirst();
            if (removed != null) {
                double oldWeight = actionWeights.get(removed);
                actionWeights.put(removed, Math.max(0, oldWeight - learningSpeed * 0.5));
            }
        }

        recentActions.addLast(action);
        double currentWeight = actionWeights.get(action);
        actionWeights.put(action, Math.min(1.0, currentWeight + learningSpeed));

        totalActions++;
        lastUpdateTime = System.currentTimeMillis();

        recalculateRatios();
    }

    private void recalculateRatios() {
        if (recentActions.isEmpty()) return;

        int meleeCount = 0;
        int rangedCount = 0;
        int shieldCount = 0;
        int jumpCritCount = 0;
        int environmentalCount = 0;
        int strafeLeftCount = 0;
        int strafeRightCount = 0;
        int backPedalCount = 0;
        int rushCount = 0;

        for (CombatAction action : recentActions) {
            switch (action) {
                case MELEE_ATTACK -> meleeCount++;
                case RANGED_ATTACK -> rangedCount++;
                case SHIELD_BLOCK -> shieldCount++;
                case JUMP_CRIT -> jumpCritCount++;
                case ENVIRONMENTAL_KILL -> environmentalCount++;
                case STRAFE_LEFT -> strafeLeftCount++;
                case STRAFE_RIGHT -> strafeRightCount++;
                case BACK_PEDAL -> backPedalCount++;
                case RUSH_FORWARD -> rushCount++;
                default -> {}
            }
        }

        int size = recentActions.size();
        int combatActions = meleeCount + rangedCount;

        if (combatActions > 0) {
            meleeRatio = (double) meleeCount / combatActions;
            rangedRatio = (double) rangedCount / combatActions;
        }

        shieldUsageRatio = (double) shieldCount / size;
        jumpCritRatio = (double) jumpCritCount / size;
        environmentalKillRatio = (double) environmentalCount / size;

        int totalMovement = strafeLeftCount + strafeRightCount + backPedalCount + rushCount;
        if (totalMovement > 0) {
            int circleStrafe = Math.min(strafeLeftCount, strafeRightCount);
            if (circleStrafe > totalMovement * 0.3) {
                dominantMovementPattern = MovementPattern.CIRCLE_STRAFE;
            } else if (backPedalCount > totalMovement * 0.4) {
                dominantMovementPattern = MovementPattern.KITING;
            } else if (rushCount > totalMovement * 0.4) {
                dominantMovementPattern = MovementPattern.AGGRESSIVE;
            } else {
                dominantMovementPattern = MovementPattern.NEUTRAL;
            }
        }
    }

    public void applyDecay() {
        double decayRate = AdaptiveMobs.getConfig().getDecayRate();

        for (CombatAction action : CombatAction.values()) {
            double current = actionWeights.get(action);
            actionWeights.put(action, Math.max(0, current - decayRate));
        }

        meleeRatio = Math.max(0, meleeRatio - decayRate * 0.1);
        rangedRatio = Math.max(0, rangedRatio - decayRate * 0.1);
        shieldUsageRatio = Math.max(0, shieldUsageRatio - decayRate * 0.1);
        jumpCritRatio = Math.max(0, jumpCritRatio - decayRate * 0.1);
        environmentalKillRatio = Math.max(0, environmentalKillRatio - decayRate * 0.1);
    }

    public UUID getPlayerUuid() {
        return playerUuid;
    }

    public double getMeleeRatio() {
        return meleeRatio;
    }

    public double getRangedRatio() {
        return rangedRatio;
    }

    public double getShieldUsageRatio() {
        return shieldUsageRatio;
    }

    public double getJumpCritRatio() {
        return jumpCritRatio;
    }

    public double getEnvironmentalKillRatio() {
        return environmentalKillRatio;
    }

    public MovementPattern getDominantMovementPattern() {
        return dominantMovementPattern;
    }

    public int getTotalActions() {
        return totalActions;
    }

    public boolean hasEnoughData() {
        return totalActions >= AdaptiveMobs.getConfig().getMinActionsForAdaptation();
    }

    public double getActionWeight(CombatAction action) {
        return actionWeights.getOrDefault(action, 0.0);
    }

    public boolean prefersRanged() {
        return rangedRatio >= AdaptiveMobs.getConfig().getRangedThreshold();
    }

    public boolean prefersMelee() {
        return meleeRatio >= AdaptiveMobs.getConfig().getMeleeThreshold();
    }

    public boolean usesShieldFrequently() {
        return shieldUsageRatio >= AdaptiveMobs.getConfig().getShieldThreshold();
    }

    public boolean usesJumpCritsFrequently() {
        return jumpCritRatio >= AdaptiveMobs.getConfig().getJumpCritThreshold();
    }

    public boolean usesEnvironmentalKills() {
        return environmentalKillRatio >= AdaptiveMobs.getConfig().getEnvironmentalKillThreshold();
    }

    public Map<String, Object> serialize() {
        Map<String, Object> data = new HashMap<>();
        data.put("playerUuid", playerUuid.toString());
        data.put("totalActions", totalActions);
        data.put("meleeRatio", meleeRatio);
        data.put("rangedRatio", rangedRatio);
        data.put("shieldUsageRatio", shieldUsageRatio);
        data.put("jumpCritRatio", jumpCritRatio);
        data.put("environmentalKillRatio", environmentalKillRatio);
        data.put("dominantMovementPattern", dominantMovementPattern.name());

        Map<String, Double> weights = new HashMap<>();
        for (Map.Entry<CombatAction, Double> entry : actionWeights.entrySet()) {
            weights.put(entry.getKey().name(), entry.getValue());
        }
        data.put("actionWeights", weights);

        return data;
    }

    @SuppressWarnings("unchecked")
    public static PlayerCombatProfile deserialize(Map<String, Object> data) {
        UUID uuid = UUID.fromString((String) data.get("playerUuid"));
        PlayerCombatProfile profile = new PlayerCombatProfile(uuid);

        profile.totalActions = ((Number) data.get("totalActions")).intValue();
        profile.meleeRatio = ((Number) data.get("meleeRatio")).doubleValue();
        profile.rangedRatio = ((Number) data.get("rangedRatio")).doubleValue();
        profile.shieldUsageRatio = ((Number) data.get("shieldUsageRatio")).doubleValue();
        profile.jumpCritRatio = ((Number) data.get("jumpCritRatio")).doubleValue();
        profile.environmentalKillRatio = ((Number) data.get("environmentalKillRatio")).doubleValue();
        profile.dominantMovementPattern = MovementPattern.valueOf((String) data.get("dominantMovementPattern"));

        Map<String, Double> weights = (Map<String, Double>) data.get("actionWeights");
        if (weights != null) {
            for (Map.Entry<String, Double> entry : weights.entrySet()) {
                try {
                    CombatAction action = CombatAction.valueOf(entry.getKey());
                    profile.actionWeights.put(action, entry.getValue());
                } catch (IllegalArgumentException ignored) {
                }
            }
        }

        return profile;
    }

    public enum MovementPattern {
        AGGRESSIVE,
        KITING,
        CIRCLE_STRAFE,
        NEUTRAL
    }
}
