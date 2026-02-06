package com.trast.adaptivemobs.tactics;

import com.trast.adaptivemobs.AdaptiveMobs;
import com.trast.adaptivemobs.tracking.PlayerCombatProfile;
import net.minecraft.entity.LivingEntity;
import net.minecraft.entity.mob.HostileEntity;
import net.minecraft.entity.mob.MobEntity;
import net.minecraft.server.network.ServerPlayerEntity;
import net.minecraft.util.math.Box;
import net.minecraft.util.math.Vec3d;

import java.util.*;
import java.util.concurrent.ConcurrentHashMap;

public class PackTacticsManager {
    private static final double PACK_RANGE = 16.0;
    private static final int MIN_PACK_SIZE = 2;
    private static final int MAX_PACK_SIZE = 6;

    private final Map<UUID, PackInfo> activePacks = new ConcurrentHashMap<>();
    private final Map<UUID, UUID> mobToPackMap = new ConcurrentHashMap<>();

    public void updatePackTactics(MobEntity mob, ServerPlayerEntity target) {
        if (!AdaptiveMobs.getConfig().isPackTacticsEnabled()) return;
        if (!(mob instanceof HostileEntity)) return;

        UUID packId = mobToPackMap.get(mob.getUuid());
        PackInfo pack = packId != null ? activePacks.get(packId) : null;

        if (pack == null || !pack.isValid()) {
            pack = findOrCreatePack(mob, target);
        }

        if (pack != null && pack.members.size() >= MIN_PACK_SIZE) {
            applyPackTactics(mob, target, pack);
        }
    }

    private PackInfo findOrCreatePack(MobEntity mob, ServerPlayerEntity target) {
        Box searchBox = new Box(
                mob.getX() - PACK_RANGE, mob.getY() - 4, mob.getZ() - PACK_RANGE,
                mob.getX() + PACK_RANGE, mob.getY() + 4, mob.getZ() + PACK_RANGE
        );

        List<MobEntity> nearbyMobs = mob.getWorld().getEntitiesByClass(
                MobEntity.class,
                searchBox,
                e -> e instanceof HostileEntity &&
                     e.isAlive() &&
                     e.getTarget() == target &&
                     e.getClass() == mob.getClass()
        );

        if (nearbyMobs.size() < MIN_PACK_SIZE) {
            return null;
        }

        List<MobEntity> packMembers = nearbyMobs.subList(0, Math.min(nearbyMobs.size(), MAX_PACK_SIZE));

        PackInfo pack = new PackInfo(UUID.randomUUID(), target.getUuid(), mob.getClass());
        for (MobEntity member : packMembers) {
            pack.members.add(member.getUuid());
            mobToPackMap.put(member.getUuid(), pack.id);
        }

        activePacks.put(pack.id, pack);
        assignPackRoles(pack, packMembers, target);

        return pack;
    }

    private void assignPackRoles(PackInfo pack, List<MobEntity> members, ServerPlayerEntity target) {
        PlayerCombatProfile profile = AdaptiveMobs.getCombatTracker().getProfile(target);

        members.sort((a, b) -> Double.compare(
                a.squaredDistanceTo(target),
                b.squaredDistanceTo(target)
        ));

        for (int i = 0; i < members.size(); i++) {
            MobEntity member = members.get(i);
            PackRole role;

            if (profile.usesShieldFrequently()) {
                if (i == 0) {
                    role = PackRole.DISTRACTOR;
                } else if (i % 2 == 0) {
                    role = PackRole.FLANKER_LEFT;
                } else {
                    role = PackRole.FLANKER_RIGHT;
                }
            } else if (profile.prefersRanged()) {
                if (i < 2) {
                    role = PackRole.RUSHER;
                } else {
                    role = PackRole.SUPPORT;
                }
            } else {
                if (i == 0) {
                    role = PackRole.TANK;
                } else if (i % 3 == 0) {
                    role = PackRole.FLANKER_LEFT;
                } else if (i % 3 == 1) {
                    role = PackRole.FLANKER_RIGHT;
                } else {
                    role = PackRole.SUPPORT;
                }
            }

            pack.roles.put(member.getUuid(), role);
        }
    }

    private void applyPackTactics(MobEntity mob, ServerPlayerEntity target, PackInfo pack) {
        PackRole role = pack.roles.getOrDefault(mob.getUuid(), PackRole.SUPPORT);
        double strength = AdaptiveMobs.getConfig().getAdaptationStrength();

        switch (role) {
            case TANK -> applyTankBehavior(mob, target, strength);
            case FLANKER_LEFT -> applyFlankerBehavior(mob, target, -1, strength);
            case FLANKER_RIGHT -> applyFlankerBehavior(mob, target, 1, strength);
            case DISTRACTOR -> applyDistractorBehavior(mob, target, strength);
            case RUSHER -> applyRusherBehavior(mob, target, strength);
            case SUPPORT -> applySupportBehavior(mob, target, pack, strength);
        }
    }

    private void applyTankBehavior(MobEntity mob, ServerPlayerEntity target, double strength) {
        mob.getMoveControl().moveTo(target.getX(), target.getY(), target.getZ(), 0.9 + 0.1 * strength);
    }

    private void applyFlankerBehavior(MobEntity mob, ServerPlayerEntity target, int direction, double strength) {
        Vec3d toTarget = new Vec3d(
                target.getX() - mob.getX(),
                0,
                target.getZ() - mob.getZ()
        ).normalize();

        double perpX = -toTarget.z * direction;
        double perpZ = toTarget.x * direction;

        double flankDistance = 4.0 + 2.0 * strength;
        double targetX = target.getX() + perpX * flankDistance + toTarget.x * 2;
        double targetZ = target.getZ() + perpZ * flankDistance + toTarget.z * 2;

        mob.getMoveControl().moveTo(targetX, target.getY(), targetZ, 1.0 + 0.15 * strength);
    }

    private void applyDistractorBehavior(MobEntity mob, ServerPlayerEntity target, double strength) {
        double distance = mob.distanceTo(target);

        if (distance < 3.0) {
            Vec3d away = new Vec3d(
                    mob.getX() - target.getX(),
                    0,
                    mob.getZ() - target.getZ()
            ).normalize();

            mob.getMoveControl().moveTo(
                    mob.getX() + away.x * 4,
                    mob.getY(),
                    mob.getZ() + away.z * 4,
                    1.1 + 0.1 * strength
            );
        } else if (distance > 6.0) {
            mob.getMoveControl().moveTo(target.getX(), target.getY(), target.getZ(), 1.0);
        }

        mob.getLookControl().lookAt(target, 30.0F, 30.0F);
    }

    private void applyRusherBehavior(MobEntity mob, ServerPlayerEntity target, double strength) {
        var speedAttr = mob.getAttributeInstance(net.minecraft.entity.attribute.EntityAttributes.GENERIC_MOVEMENT_SPEED);
        if (speedAttr != null) {
            double baseSpeed = speedAttr.getBaseValue();
            speedAttr.setBaseValue(Math.min(baseSpeed * 1.2, baseSpeed + 0.03 * strength));
        }

        mob.getMoveControl().moveTo(target.getX(), target.getY(), target.getZ(), 1.2 + 0.1 * strength);
    }

    private void applySupportBehavior(MobEntity mob, ServerPlayerEntity target, PackInfo pack, double strength) {
        Vec3d avgPosition = Vec3d.ZERO;
        int count = 0;

        for (UUID memberId : pack.members) {
            if (!memberId.equals(mob.getUuid())) {
                MobEntity member = findMobByUuid(mob, memberId);
                if (member != null && member.isAlive()) {
                    avgPosition = avgPosition.add(member.getPos());
                    count++;
                }
            }
        }

        if (count > 0) {
            avgPosition = avgPosition.multiply(1.0 / count);
            Vec3d toTarget = target.getPos().subtract(avgPosition).normalize();

            mob.getMoveControl().moveTo(
                    avgPosition.x + toTarget.x * 3,
                    target.getY(),
                    avgPosition.z + toTarget.z * 3,
                    0.9 + 0.05 * strength
            );
        }
    }

    private MobEntity findMobByUuid(MobEntity reference, UUID uuid) {
        Box searchBox = new Box(
                reference.getX() - 20, reference.getY() - 5, reference.getZ() - 20,
                reference.getX() + 20, reference.getY() + 5, reference.getZ() + 20
        );

        List<MobEntity> entities = reference.getWorld().getEntitiesByClass(
                MobEntity.class,
                searchBox,
                e -> e.getUuid().equals(uuid)
        );

        return entities.isEmpty() ? null : entities.get(0);
    }

    public void removeMob(UUID mobUuid) {
        UUID packId = mobToPackMap.remove(mobUuid);
        if (packId != null) {
            PackInfo pack = activePacks.get(packId);
            if (pack != null) {
                pack.members.remove(mobUuid);
                pack.roles.remove(mobUuid);
                if (pack.members.isEmpty()) {
                    activePacks.remove(packId);
                }
            }
        }
    }

    public void cleanup() {
        activePacks.entrySet().removeIf(entry -> !entry.getValue().isValid());
        mobToPackMap.entrySet().removeIf(entry -> !activePacks.containsKey(entry.getValue()));
    }

    public enum PackRole {
        TANK,
        FLANKER_LEFT,
        FLANKER_RIGHT,
        DISTRACTOR,
        RUSHER,
        SUPPORT
    }

    public static class PackInfo {
        public final UUID id;
        public final UUID targetPlayerId;
        public final Class<? extends MobEntity> mobType;
        public final Set<UUID> members = new HashSet<>();
        public final Map<UUID, PackRole> roles = new HashMap<>();
        public final long createdAt;

        public PackInfo(UUID id, UUID targetPlayerId, Class<? extends MobEntity> mobType) {
            this.id = id;
            this.targetPlayerId = targetPlayerId;
            this.mobType = mobType;
            this.createdAt = System.currentTimeMillis();
        }

        public boolean isValid() {
            return !members.isEmpty() && System.currentTimeMillis() - createdAt < 60000;
        }
    }
}
