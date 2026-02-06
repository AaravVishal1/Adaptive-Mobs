package com.trast.adaptivemobs.ai;

import net.minecraft.entity.LivingEntity;
import net.minecraft.entity.ai.goal.PounceAtTargetGoal;
import net.minecraft.entity.mob.SpiderEntity;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.util.math.Vec3d;

public class AdaptiveSpiderLeapGoal extends PounceAtTargetGoal {
    private final SpiderEntity spider;
    private final float leapVelocity;
    private final double adaptationStrength;
    private int leapCooldown;

    public AdaptiveSpiderLeapGoal(SpiderEntity spider, float velocity, double adaptationStrength) {
        super(spider, velocity);
        this.spider = spider;
        this.leapVelocity = velocity;
        this.adaptationStrength = adaptationStrength;
        this.leapCooldown = 0;
    }

    @Override
    public boolean canStart() {
        if (leapCooldown > 0) {
            leapCooldown--;
            return false;
        }
        return super.canStart();
    }

    @Override
    public void start() {
        LivingEntity target = spider.getTarget();
        if (target == null) {
            super.start();
            return;
        }

        Vec3d direction = new Vec3d(
                target.getX() - spider.getX(),
                0.0,
                target.getZ() - spider.getZ()
        ).normalize();

        double predictedX = target.getX() + target.getVelocity().x * 5 * adaptationStrength;
        double predictedZ = target.getZ() + target.getVelocity().z * 5 * adaptationStrength;

        Vec3d predictedDirection = new Vec3d(
                predictedX - spider.getX(),
                0.0,
                predictedZ - spider.getZ()
        ).normalize();

        double horizontalVelocity = leapVelocity * (0.8 + 0.2 * adaptationStrength);
        double verticalVelocity = leapVelocity * 0.6;

        spider.setVelocity(
                predictedDirection.x * horizontalVelocity,
                verticalVelocity,
                predictedDirection.z * horizontalVelocity
        );

        leapCooldown = (int) (30 / adaptationStrength);
    }

    @Override
    public void tick() {
        LivingEntity target = spider.getTarget();
        if (target instanceof PlayerEntity player) {
            if (!spider.isOnGround()) {
                Vec3d currentVel = spider.getVelocity();

                double dx = player.getX() - spider.getX();
                double dz = player.getZ() - spider.getZ();
                double dist = Math.sqrt(dx * dx + dz * dz);

                if (dist > 0) {
                    double correction = 0.02 * adaptationStrength;
                    spider.setVelocity(
                            currentVel.x + (dx / dist) * correction,
                            currentVel.y,
                            currentVel.z + (dz / dist) * correction
                    );
                }
            }
        }
    }
}
