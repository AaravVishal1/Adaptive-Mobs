package com.trast.adaptivemobs.events;

import com.trast.adaptivemobs.AdaptiveMobs;
import com.trast.adaptivemobs.tracking.CombatTracker;
import net.fabricmc.fabric.api.entity.event.v1.ServerLivingEntityEvents;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerTickEvents;
import net.fabricmc.fabric.api.event.player.AttackEntityCallback;
import net.minecraft.entity.LivingEntity;
import net.minecraft.entity.damage.DamageSource;
import net.minecraft.entity.mob.HostileEntity;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.server.network.ServerPlayerEntity;
import net.minecraft.util.ActionResult;

public class CombatEventHandler {

    public static void register() {
        registerAttackEvents();
        registerDamageEvents();
        registerTickEvents();
    }

    private static void registerAttackEvents() {
        AttackEntityCallback.EVENT.register((player, world, hand, entity, hitResult) -> {
            if (world.isClient()) return ActionResult.PASS;

            if (entity instanceof LivingEntity target && player instanceof ServerPlayerEntity serverPlayer) {
                CombatTracker tracker = AdaptiveMobs.getCombatTracker();
                DamageSource source = player.getDamageSources().playerAttack(player);
                tracker.recordAttack(serverPlayer, target, source);
            }

            return ActionResult.PASS;
        });
    }

    private static void registerDamageEvents() {
        ServerLivingEntityEvents.AFTER_DEATH.register((entity, damageSource) -> {
            if (entity instanceof HostileEntity) {
                if (damageSource.getAttacker() instanceof ServerPlayerEntity player) {
                    CombatTracker tracker = AdaptiveMobs.getCombatTracker();
                    tracker.recordEnvironmentalKill(player, entity, damageSource);
                } else if (damageSource.getSource() instanceof ServerPlayerEntity player) {
                    CombatTracker tracker = AdaptiveMobs.getCombatTracker();
                    tracker.recordEnvironmentalKill(player, entity, damageSource);
                }
            }
        });

        ServerLivingEntityEvents.ALLOW_DAMAGE.register((entity, source, amount) -> {
            if (entity instanceof ServerPlayerEntity player) {
                if (player.isBlocking()) {
                    CombatTracker tracker = AdaptiveMobs.getCombatTracker();
                    tracker.recordShieldBlock(player);
                }
            }
            return true;
        });
    }

    private static void registerTickEvents() {
        ServerTickEvents.END_SERVER_TICK.register(server -> {
            CombatTracker tracker = AdaptiveMobs.getCombatTracker();

            for (ServerPlayerEntity player : server.getPlayerManager().getPlayerList()) {
                if (player.age % 10 == 0) {
                    if (player.getAttacking() != null || isInCombat(player)) {
                        tracker.trackMovement(player);
                    }
                }
            }
        });
    }

    private static boolean isInCombat(ServerPlayerEntity player) {
        return player.getRecentDamageSource() != null && 
               player.age - player.getLastAttackTime() < 100;
    }
}
