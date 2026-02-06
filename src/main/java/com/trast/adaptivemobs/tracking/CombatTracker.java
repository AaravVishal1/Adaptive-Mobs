package com.trast.adaptivemobs.tracking;

import com.google.gson.Gson;
import com.google.gson.GsonBuilder;
import com.google.gson.reflect.TypeToken;
import com.trast.adaptivemobs.AdaptiveMobs;
import net.fabricmc.loader.api.FabricLoader;
import net.minecraft.entity.LivingEntity;
import net.minecraft.entity.damage.DamageSource;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.entity.projectile.ProjectileEntity;
import net.minecraft.item.Items;
import net.minecraft.server.network.ServerPlayerEntity;
import net.minecraft.util.math.Vec3d;

import java.io.IOException;
import java.lang.reflect.Type;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.*;
import java.util.concurrent.ConcurrentHashMap;

public class CombatTracker {
    private static final Gson GSON = new GsonBuilder().setPrettyPrinting().create();
    private static final Path PROFILES_PATH = FabricLoader.getInstance().getConfigDir().resolve("adaptive-mobs-profiles.json");

    private final Map<UUID, PlayerCombatProfile> profiles = new ConcurrentHashMap<>();
    private final Map<UUID, Vec3d> lastPositions = new ConcurrentHashMap<>();
    private final Map<UUID, Long> lastJumpTimes = new ConcurrentHashMap<>();
    private final Map<UUID, Boolean> wasOnGround = new ConcurrentHashMap<>();

    public CombatTracker() {
        loadAllProfiles();
    }

    public void loadOrCreateProfile(ServerPlayerEntity player) {
        UUID uuid = player.getUuid();
        if (!profiles.containsKey(uuid)) {
            profiles.put(uuid, new PlayerCombatProfile(uuid));
        }
    }

    public PlayerCombatProfile getProfile(UUID playerUuid) {
        return profiles.computeIfAbsent(playerUuid, PlayerCombatProfile::new);
    }

    public PlayerCombatProfile getProfile(PlayerEntity player) {
        return getProfile(player.getUuid());
    }

    public void recordAttack(PlayerEntity player, LivingEntity target, DamageSource source) {
        PlayerCombatProfile profile = getProfile(player);

        if (source.getSource() instanceof ProjectileEntity) {
            profile.recordAction(CombatAction.RANGED_ATTACK);
        } else {
            profile.recordAction(CombatAction.MELEE_ATTACK);

            if (isJumpCrit(player)) {
                profile.recordAction(CombatAction.JUMP_CRIT);
            }
        }
    }

    public void recordShieldBlock(PlayerEntity player) {
        getProfile(player).recordAction(CombatAction.SHIELD_BLOCK);
    }

    public void recordEnvironmentalKill(PlayerEntity player, LivingEntity victim, DamageSource source) {
        if (source.getName().equals("fall") || 
            source.getName().equals("lava") || 
            source.getName().equals("drown") ||
            source.getName().equals("inFire") ||
            source.getName().equals("onFire") ||
            source.getName().equals("cactus")) {
            getProfile(player).recordAction(CombatAction.ENVIRONMENTAL_KILL);
        }
    }

    public void trackMovement(ServerPlayerEntity player) {
        UUID uuid = player.getUuid();
        Vec3d currentPos = player.getPos();
        Vec3d lastPos = lastPositions.get(uuid);

        if (lastPos != null && player.getAttacking() != null) {
            Vec3d movement = currentPos.subtract(lastPos);
            Vec3d lookDir = player.getRotationVector();

            double lateral = movement.x * lookDir.z - movement.z * lookDir.x;
            double forward = movement.x * lookDir.x + movement.z * lookDir.z;

            PlayerCombatProfile profile = getProfile(player);

            if (Math.abs(lateral) > 0.1) {
                if (lateral > 0) {
                    profile.recordAction(CombatAction.STRAFE_RIGHT);
                } else {
                    profile.recordAction(CombatAction.STRAFE_LEFT);
                }
            }

            if (Math.abs(forward) > 0.1) {
                if (forward > 0) {
                    profile.recordAction(CombatAction.RUSH_FORWARD);
                } else {
                    profile.recordAction(CombatAction.BACK_PEDAL);
                }
            }
        }

        lastPositions.put(uuid, currentPos);

        boolean onGround = player.isOnGround();
        Boolean wasGround = wasOnGround.get(uuid);
        if (wasGround != null && wasGround && !onGround) {
            lastJumpTimes.put(uuid, System.currentTimeMillis());
        }
        wasOnGround.put(uuid, onGround);
    }

    private boolean isJumpCrit(PlayerEntity player) {
        if (player.isOnGround()) return false;
        if (player.isFallFlying()) return false;
        if (player.isClimbing()) return false;
        if (player.isTouchingWater()) return false;
        if (player.hasVehicle()) return false;

        return player.fallDistance > 0;
    }

    public boolean isPlayerUsingShield(PlayerEntity player) {
        return player.isBlocking() && 
               (player.getMainHandStack().isOf(Items.SHIELD) || 
                player.getOffHandStack().isOf(Items.SHIELD));
    }

    public void tickDecay() {
        for (PlayerCombatProfile profile : profiles.values()) {
            profile.applyDecay();
        }
    }

    public void resetProfile(UUID uuid) {
        profiles.put(uuid, new PlayerCombatProfile(uuid));
        saveAllProfiles();
    }

    public void saveProfile(UUID uuid) {
        saveAllProfiles();
    }

    public void saveAllProfiles() {
        try {
            List<Map<String, Object>> data = new ArrayList<>();
            for (PlayerCombatProfile profile : profiles.values()) {
                data.add(profile.serialize());
            }
            Files.createDirectories(PROFILES_PATH.getParent());
            Files.writeString(PROFILES_PATH, GSON.toJson(data));
        } catch (IOException e) {
            AdaptiveMobs.LOGGER.error("Failed to save combat profiles", e);
        }
    }

    private void loadAllProfiles() {
        if (!Files.exists(PROFILES_PATH)) return;

        try {
            String json = Files.readString(PROFILES_PATH);
            Type listType = new TypeToken<List<Map<String, Object>>>(){}.getType();
            List<Map<String, Object>> data = GSON.fromJson(json, listType);

            if (data != null) {
                for (Map<String, Object> entry : data) {
                    PlayerCombatProfile profile = PlayerCombatProfile.deserialize(entry);
                    profiles.put(profile.getPlayerUuid(), profile);
                }
            }
        } catch (IOException e) {
            AdaptiveMobs.LOGGER.error("Failed to load combat profiles", e);
        }
    }
}
