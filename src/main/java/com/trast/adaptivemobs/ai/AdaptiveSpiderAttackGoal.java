package com.trast.adaptivemobs.ai;

import net.minecraft.entity.LivingEntity;
import net.minecraft.entity.ai.goal.MeleeAttackGoal;
import net.minecraft.entity.mob.SpiderEntity;
import net.minecraft.entity.player.PlayerEntity;

public class AdaptiveSpiderAttackGoal extends MeleeAttackGoal {
    private final SpiderEntity spider;
    private final boolean flankAttack;
    private final double adaptationStrength;
    private int flankDirection;
    private int flankTicks;

    public AdaptiveSpiderAttackGoal(SpiderEntity spider, double speed, boolean pauseWhenMobIdle, boolean flankAttack, double adaptationStrength) {
        super(spider, speed, pauseWhenMobIdle);
        this.spider = spider;
        this.flankAttack = flankAttack;
        this.adaptationStrength = adaptationStrength;
        this.flankDirection = 1;
        this.flankTicks = 0;
    }

    @Override
    public void tick() {
        LivingEntity target = spider.getTarget();
        if (target == null) {
            super.tick();
            return;
        }

        if (flankAttack && target instanceof PlayerEntity player) {
            if (player.isBlocking()) {
                performFlankingBehavior(player);
                return;
            }
        }

        if (flankTicks > 0) {
            performStrafe(target);
            flankTicks--;
        }

        super.tick();
    }

    private void performFlankingBehavior(PlayerEntity player) {
        double distanceSq = spider.squaredDistanceTo(player);

        if (distanceSq < 16.0) {
            if (spider.getRandom().nextInt(30) == 0) {
                flankDirection = -flankDirection;
                flankTicks = (int) (20 + 15 * adaptationStrength);
            }

            double dx = player.getX() - spider.getX();
            double dz = player.getZ() - spider.getZ();

            double perpX = -dz * flankDirection;
            double perpZ = dx * flankDirection;

            double length = Math.sqrt(perpX * perpX + perpZ * perpZ);
            if (length > 0) {
                perpX /= length;
                perpZ /= length;
            }

            double forwardX = dx / length;
            double forwardZ = dz / length;

            double moveX = (perpX * 0.7 + forwardX * 0.3) * 2;
            double moveZ = (perpZ * 0.7 + forwardZ * 0.3) * 2;

            spider.getMoveControl().moveTo(
                    spider.getX() + moveX,
                    spider.getY(),
                    spider.getZ() + moveZ,
                    1.2 + 0.2 * adaptationStrength
            );

            spider.getLookControl().lookAt(player, 30.0F, 30.0F);
        } else {
            super.tick();
        }
    }

    private void performStrafe(LivingEntity target) {
        double dx = target.getX() - spider.getX();
        double dz = target.getZ() - spider.getZ();

        double perpX = -dz * flankDirection;
        double perpZ = dx * flankDirection;

        double length = Math.sqrt(perpX * perpX + perpZ * perpZ);
        if (length > 0) {
            perpX /= length;
            perpZ /= length;
        }

        spider.getMoveControl().moveTo(
                spider.getX() + perpX * 1.5,
                spider.getY(),
                spider.getZ() + perpZ * 1.5,
                1.0 + 0.1 * adaptationStrength
        );

        spider.getLookControl().lookAt(target, 30.0F, 30.0F);
    }

    @Override
    protected void attack(LivingEntity target, double squaredDistance) {
        if (flankAttack && target instanceof PlayerEntity player && player.isBlocking()) {
            if (flankTicks <= 5) {
                super.attack(target, squaredDistance);
            }
        } else {
            super.attack(target, squaredDistance);
        }
    }
}
