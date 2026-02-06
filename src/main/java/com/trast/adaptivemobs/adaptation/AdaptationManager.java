package com.trast.adaptivemobs.adaptation;

import com.trast.adaptivemobs.AdaptiveMobs;
import com.trast.adaptivemobs.feedback.AdaptationFeedback;
import com.trast.adaptivemobs.scaling.DifficultyScaling;
import com.trast.adaptivemobs.tactics.PackTacticsManager;
import com.trast.adaptivemobs.tracking.PlayerCombatProfile;
import net.minecraft.entity.mob.*;
import net.minecraft.server.network.ServerPlayerEntity;

import java.util.*;
import java.util.concurrent.ConcurrentHashMap;

public class AdaptationManager {
    private final Map<Class<? extends MobEntity>, MobAdapter> adapters = new HashMap<>();
    private final Map<UUID, Long> adaptationCooldowns = new ConcurrentHashMap<>();
    private final Map<UUID, AdaptationState> mobStates = new ConcurrentHashMap<>();
    private final PackTacticsManager packTacticsManager = new PackTacticsManager();

    public AdaptationManager() {
        registerAdapters();
    }

    private void registerAdapters() {
        adapters.put(ZombieEntity.class, new ZombieAdapter());
        adapters.put(HuskEntity.class, new ZombieAdapter());
        adapters.put(DrownedEntity.class, new ZombieAdapter());
        adapters.put(SkeletonEntity.class, new SkeletonAdapter());
        adapters.put(StrayEntity.class, new SkeletonAdapter());
        adapters.put(WitherSkeletonEntity.class, new SkeletonAdapter());
        adapters.put(CreeperEntity.class, new CreeperAdapter());
        adapters.put(SpiderEntity.class, new SpiderAdapter());
        adapters.put(CaveSpiderEntity.class, new SpiderAdapter());
        adapters.put(EndermanEntity.class, new EndermanAdapter());
        adapters.put(WitchEntity.class, new WitchAdapter());
        adapters.put(PillagerEntity.class, new PillagerAdapter());
        adapters.put(VindicatorEntity.class, new VindicatorAdapter());
        adapters.put(BlazeEntity.class, new BlazeAdapter());
        adapters.put(GhastEntity.class, new GhastAdapter());
        adapters.put(PhantomEntity.class, new PhantomAdapter());
        adapters.put(GuardianEntity.class, new GuardianAdapter());
        adapters.put(ElderGuardianEntity.class, new GuardianAdapter());
    }

    public void tryAdapt(MobEntity mob, ServerPlayerEntity player) {
        if (!AdaptiveMobs.getConfig().isEnabled()) return;
        if (mob == null || player == null) return;
        if (!isAdaptationEnabled(mob)) return;

        UUID mobUuid = mob.getUuid();
        long currentTime = System.currentTimeMillis();
        Long lastAdaptation = adaptationCooldowns.get(mobUuid);

        int cooldownMs = AdaptiveMobs.getConfig().getAdaptationCooldownTicks() * 50;
        if (lastAdaptation != null && currentTime - lastAdaptation < cooldownMs) {
            return;
        }

        PlayerCombatProfile profile = AdaptiveMobs.getCombatTracker().getProfile(player);
        if (!profile.hasEnoughData()) return;

        double scalingMultiplier = DifficultyScaling.calculateLocationMultiplier(mob, player);

        MobAdapter adapter = findAdapter(mob.getClass());
        if (adapter != null && adapter.canAdapt(mob)) {
            adapter.adapt(mob, player, profile);
            adaptationCooldowns.put(mobUuid, currentTime);
            AdaptationState state = updateMobState(mobUuid, profile);

            sendFeedback(mob, player, state);

            packTacticsManager.updatePackTactics(mob, player);
        }
    }

    private void sendFeedback(MobEntity mob, ServerPlayerEntity player, AdaptationState state) {
        if (state.counterMelee) {
            AdaptationFeedback.onMobAdapted(mob, player, AdaptationFeedback.AdaptationType.COUNTER_MELEE);
        } else if (state.counterRanged) {
            AdaptationFeedback.onMobAdapted(mob, player, AdaptationFeedback.AdaptationType.COUNTER_RANGED);
        } else if (state.counterShield) {
            AdaptationFeedback.onMobAdapted(mob, player, AdaptationFeedback.AdaptationType.COUNTER_SHIELD);
        }
    }

    private boolean isAdaptationEnabled(MobEntity mob) {
        var config = AdaptiveMobs.getConfig();

        if (mob instanceof ZombieEntity) return config.isZombieAdaptationEnabled();
        if (mob instanceof SkeletonEntity) return config.isSkeletonAdaptationEnabled();
        if (mob instanceof CreeperEntity) return config.isCreeperAdaptationEnabled();
        if (mob instanceof SpiderEntity) return config.isSpiderAdaptationEnabled();
        if (mob instanceof EndermanEntity) return config.isEndermanAdaptationEnabled();
        if (mob instanceof WitchEntity) return config.isWitchAdaptationEnabled();
        if (mob instanceof PillagerEntity) return config.isPillagerAdaptationEnabled();
        if (mob instanceof VindicatorEntity) return config.isVindicatorAdaptationEnabled();
        if (mob instanceof BlazeEntity) return config.isBlazeAdaptationEnabled();
        if (mob instanceof GhastEntity) return config.isGhastAdaptationEnabled();
        if (mob instanceof PhantomEntity) return config.isPhantomAdaptationEnabled();
        if (mob instanceof GuardianEntity) return config.isGuardianAdaptationEnabled();

        return false;
    }

    private MobAdapter findAdapter(Class<? extends MobEntity> mobClass) {
        MobAdapter adapter = adapters.get(mobClass);
        if (adapter != null) return adapter;

        for (Map.Entry<Class<? extends MobEntity>, MobAdapter> entry : adapters.entrySet()) {
            if (entry.getKey().isAssignableFrom(mobClass)) {
                return entry.getValue();
            }
        }

        return null;
    }

    private AdaptationState updateMobState(UUID mobUuid, PlayerCombatProfile profile) {
        AdaptationState state = mobStates.computeIfAbsent(mobUuid, k -> new AdaptationState());

        if (profile.prefersMelee()) state.counterMelee = true;
        if (profile.prefersRanged()) state.counterRanged = true;
        if (profile.usesShieldFrequently()) state.counterShield = true;
        if (profile.usesJumpCritsFrequently()) state.counterJumpCrit = true;
        if (profile.usesEnvironmentalKills()) state.avoidEnvironmental = true;
        state.counterMovement = profile.getDominantMovementPattern();

        return state;
    }

    public AdaptationState getMobState(UUID mobUuid) {
        return mobStates.get(mobUuid);
    }

    public PackTacticsManager getPackTacticsManager() {
        return packTacticsManager;
    }

    public void resetMob(MobEntity mob) {
        UUID mobUuid = mob.getUuid();
        mobStates.remove(mobUuid);
        adaptationCooldowns.remove(mobUuid);

        MobAdapter adapter = findAdapter(mob.getClass());
        if (adapter != null) {
            adapter.reset(mob);
        }
    }

    public void cleanupDeadMobs(Set<UUID> aliveMobs) {
        mobStates.keySet().removeIf(uuid -> !aliveMobs.contains(uuid));
        adaptationCooldowns.keySet().removeIf(uuid -> !aliveMobs.contains(uuid));
    }

    public static class AdaptationState {
        public boolean counterMelee = false;
        public boolean counterRanged = false;
        public boolean counterShield = false;
        public boolean counterJumpCrit = false;
        public boolean avoidEnvironmental = false;
        public PlayerCombatProfile.MovementPattern counterMovement = PlayerCombatProfile.MovementPattern.NEUTRAL;
    }
}
