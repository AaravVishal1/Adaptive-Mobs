package com.trast.adaptivemobs.ai;

import net.minecraft.entity.LivingEntity;
import net.minecraft.entity.ai.goal.CreeperIgniteGoal;
import net.minecraft.entity.mob.CreeperEntity;
import net.minecraft.entity.player.PlayerEntity;

public class AdaptiveCreeperSwellGoal extends CreeperIgniteGoal {
    private final CreeperEntity creeper;
    private final int customFuseTime;
    private final boolean retreatWhenHit;
    private final double adaptationStrength;
    private int recentlyHitTicks;
    private boolean wasHit;

    public AdaptiveCreeperSwellGoal(CreeperEntity creeper, int fuseTime, boolean retreatWhenHit, double adaptationStrength) {
        super(creeper);
        this.creeper = creeper;
        this.customFuseTime = fuseTime;
        this.retreatWhenHit = retreatWhenHit;
        this.adaptationStrength = adaptationStrength;
        this.recentlyHitTicks = 0;
        this.wasHit = false;
    }

    @Override
    public void start() {
        creeper.fuseTime = customFuseTime;
        super.start();
    }

    @Override
    public void tick() {
        if (creeper.hurtTime > 0 && !wasHit) {
            wasHit = true;
            recentlyHitTicks = (int) (40 * adaptationStrength);
        }

        if (recentlyHitTicks > 0) {
            recentlyHitTicks--;
            if (recentlyHitTicks == 0) {
                wasHit = false;
            }
        }

        LivingEntity target = creeper.getTarget();

        if (retreatWhenHit && wasHit && target != null) {
            retreatAndReset(target);
            return;
        }

        if (target instanceof PlayerEntity player) {
            double distanceSq = creeper.squaredDistanceTo(player);

            if (distanceSq < 6.25) {
                performSmartApproach(player);
            }
        }

        super.tick();
    }

    private void retreatAndReset(LivingEntity target) {
        creeper.setFuseSpeed(-1);

        double dx = creeper.getX() - target.getX();
        double dz = creeper.getZ() - target.getZ();

        double length = Math.sqrt(dx * dx + dz * dz);
        if (length > 0) {
            dx /= length;
            dz /= length;
        }

        double retreatDistance = 4.0 * adaptationStrength;
        creeper.getMoveControl().moveTo(
                creeper.getX() + dx * retreatDistance,
                creeper.getY(),
                creeper.getZ() + dz * retreatDistance,
                1.3
        );
    }

    private void performSmartApproach(PlayerEntity player) {
        if (player.isBlocking()) {
            double dx = player.getX() - creeper.getX();
            double dz = player.getZ() - creeper.getZ();

            int direction = creeper.getRandom().nextBoolean() ? 1 : -1;
            double perpX = -dz * direction;
            double perpZ = dx * direction;

            double length = Math.sqrt(perpX * perpX + perpZ * perpZ);
            if (length > 0) {
                perpX /= length;
                perpZ /= length;
            }

            creeper.getMoveControl().moveTo(
                    creeper.getX() + perpX * 2,
                    creeper.getY(),
                    creeper.getZ() + perpZ * 2,
                    1.1
            );
        }

        creeper.getLookControl().lookAt(player, 30.0F, 30.0F);
    }

    @Override
    public void stop() {
        super.stop();
        wasHit = false;
        recentlyHitTicks = 0;
    }
}
