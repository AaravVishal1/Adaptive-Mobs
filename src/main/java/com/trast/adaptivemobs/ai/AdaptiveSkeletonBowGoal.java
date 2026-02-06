package com.trast.adaptivemobs.ai;

import net.minecraft.entity.LivingEntity;
import net.minecraft.entity.ai.goal.BowAttackGoal;
import net.minecraft.entity.mob.AbstractSkeletonEntity;
import net.minecraft.entity.ai.RangedAttackMob;
import net.minecraft.entity.mob.HostileEntity;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.entity.projectile.PersistentProjectileEntity;
import net.minecraft.entity.projectile.ProjectileUtil;
import net.minecraft.item.BowItem;
import net.minecraft.item.Items;
import net.minecraft.sound.SoundEvents;

public class AdaptiveSkeletonBowGoal<T extends HostileEntity & RangedAttackMob> extends BowAttackGoal<T> {
    private final AbstractSkeletonEntity skeleton;
    private final double strafeSpeed;
    private final boolean keepDistance;
    private final double adaptationStrength;
    private int strafeDirection;
    private int strafeCooldown;
    private int shotDelay;
    private boolean shouldDelayShot;

    public AdaptiveSkeletonBowGoal(AbstractSkeletonEntity skeleton, double speed, int attackInterval, float range, boolean keepDistance, double adaptationStrength) {
        super((T) skeleton, speed, attackInterval, range);
        this.skeleton = skeleton;
        this.strafeSpeed = speed;
        this.keepDistance = keepDistance;
        this.adaptationStrength = adaptationStrength;
        this.strafeDirection = 1;
        this.strafeCooldown = 0;
        this.shotDelay = 0;
        this.shouldDelayShot = false;
    }

    @Override
    public void tick() {
        LivingEntity target = skeleton.getTarget();
        if (target == null) {
            super.tick();
            return;
        }

        double distanceSq = skeleton.squaredDistanceTo(target);

        if (keepDistance && distanceSq < 36.0) {
            retreatFromTarget(target);
        }

        if (strafeCooldown <= 0) {
            if (skeleton.getRandom().nextInt(20) == 0) {
                strafeDirection = -strafeDirection;
                strafeCooldown = (int) (20 + skeleton.getRandom().nextInt(20) / adaptationStrength);
            }
        } else {
            strafeCooldown--;
        }

        if (target instanceof PlayerEntity player && player.isBlocking()) {
            performAntiShieldBehavior(player);
            return;
        }

        super.tick();
    }

    private void retreatFromTarget(LivingEntity target) {
        double dx = skeleton.getX() - target.getX();
        double dz = skeleton.getZ() - target.getZ();

        double length = Math.sqrt(dx * dx + dz * dz);
        if (length > 0) {
            dx /= length;
            dz /= length;
        }

        double retreatDistance = 3.0 * adaptationStrength;
        skeleton.getMoveControl().moveTo(
                skeleton.getX() + dx * retreatDistance,
                skeleton.getY(),
                skeleton.getZ() + dz * retreatDistance,
                strafeSpeed
        );

        skeleton.getLookControl().lookAt(target, 30.0F, 30.0F);
    }

    private void performAntiShieldBehavior(PlayerEntity player) {
        double dx = player.getX() - skeleton.getX();
        double dz = player.getZ() - skeleton.getZ();

        double perpX = -dz * strafeDirection;
        double perpZ = dx * strafeDirection;

        double length = Math.sqrt(perpX * perpX + perpZ * perpZ);
        if (length > 0) {
            perpX /= length;
            perpZ /= length;
        }

        skeleton.getMoveControl().moveTo(
                skeleton.getX() + perpX * 3,
                skeleton.getY(),
                skeleton.getZ() + perpZ * 3,
                strafeSpeed * 1.2
        );

        skeleton.getLookControl().lookAt(player, 30.0F, 30.0F);

        if (shotDelay <= 0 && skeleton.isUsingItem()) {
            shootArrow(player);
            shotDelay = (int) (30 / adaptationStrength);
        } else {
            shotDelay--;
        }
    }

    private void shootArrow(LivingEntity target) {
        if (!skeleton.getMainHandStack().isOf(Items.BOW)) return;

        PersistentProjectileEntity arrow = ProjectileUtil.createArrowProjectile(
                skeleton, skeleton.getMainHandStack(), 1.0F
        );

        double dx = target.getX() - skeleton.getX();
        double dy = target.getBodyY(0.3333333333333333) - arrow.getY();
        double dz = target.getZ() - skeleton.getZ();
        double horizontalDist = Math.sqrt(dx * dx + dz * dz);

        arrow.setVelocity(dx, dy + horizontalDist * 0.2, dz, 1.6F, (float)(14 - skeleton.getWorld().getDifficulty().getId() * 4));

        skeleton.playSound(SoundEvents.ENTITY_SKELETON_SHOOT, 1.0F, 1.0F / (skeleton.getRandom().nextFloat() * 0.4F + 0.8F));
        skeleton.getWorld().spawnEntity(arrow);
    }
}
