package com.trast.adaptivemobs.feedback;

import com.trast.adaptivemobs.AdaptiveMobs;
import net.minecraft.entity.mob.MobEntity;
import net.minecraft.particle.ParticleTypes;
import net.minecraft.server.network.ServerPlayerEntity;
import net.minecraft.server.world.ServerWorld;
import net.minecraft.sound.SoundCategory;
import net.minecraft.sound.SoundEvents;
import net.minecraft.text.Text;
import net.minecraft.util.Formatting;

public class AdaptationFeedback {

    public static void onMobAdapted(MobEntity mob, ServerPlayerEntity player, AdaptationType type) {
        if (!AdaptiveMobs.getConfig().isVisualFeedbackEnabled()) return;

        if (AdaptiveMobs.getConfig().isDebugMode()) {
            showDebugFeedback(mob, player, type);
        }

        spawnAdaptationParticles(mob, type);

        if (AdaptiveMobs.getConfig().isAudioFeedbackEnabled()) {
            playAdaptationSound(mob, type);
        }
    }

    private static void showDebugFeedback(MobEntity mob, ServerPlayerEntity player, AdaptationType type) {
        String mobName = mob.getType().getName().getString();
        String message = String.format("[Debug] %s adapted: %s", mobName, type.getDescription());

        player.sendMessage(Text.literal(message).formatted(Formatting.DARK_GRAY), true);
    }

    private static void spawnAdaptationParticles(MobEntity mob, AdaptationType type) {
        if (!(mob.getWorld() instanceof ServerWorld world)) return;

        double x = mob.getX();
        double y = mob.getY() + mob.getHeight() + 0.5;
        double z = mob.getZ();

        switch (type) {
            case COUNTER_MELEE -> {
                world.spawnParticles(ParticleTypes.ANGRY_VILLAGER, x, y, z, 3, 0.3, 0.2, 0.3, 0);
            }
            case COUNTER_RANGED -> {
                world.spawnParticles(ParticleTypes.CRIT, x, y, z, 5, 0.4, 0.3, 0.4, 0.1);
            }
            case COUNTER_SHIELD -> {
                world.spawnParticles(ParticleTypes.ENCHANTED_HIT, x, y, z, 4, 0.3, 0.2, 0.3, 0.05);
            }
            case COUNTER_JUMPCRIT -> {
                world.spawnParticles(ParticleTypes.SWEEP_ATTACK, x, y - 0.5, z, 1, 0, 0, 0, 0);
            }
            case AVOID_ENVIRONMENTAL -> {
                world.spawnParticles(ParticleTypes.SMOKE, x, y, z, 6, 0.4, 0.3, 0.4, 0.02);
            }
            case PACK_TACTICS -> {
                world.spawnParticles(ParticleTypes.SOUL, x, y, z, 3, 0.3, 0.2, 0.3, 0);
            }
            case SPEED_BOOST -> {
                world.spawnParticles(ParticleTypes.CLOUD, x, y - 0.5, z, 4, 0.2, 0.1, 0.2, 0.02);
            }
        }
    }

    private static void playAdaptationSound(MobEntity mob, AdaptationType type) {
        if (!(mob.getWorld() instanceof ServerWorld world)) return;

        float volume = (float) AdaptiveMobs.getConfig().getFeedbackVolume();
        float pitch = 0.8f + world.random.nextFloat() * 0.4f;

        switch (type) {
            case COUNTER_MELEE, COUNTER_RANGED -> {
                world.playSound(null, mob.getX(), mob.getY(), mob.getZ(),
                        SoundEvents.ENTITY_EXPERIENCE_ORB_PICKUP, SoundCategory.HOSTILE,
                        volume * 0.3f, pitch * 0.7f);
            }
            case COUNTER_SHIELD -> {
                world.playSound(null, mob.getX(), mob.getY(), mob.getZ(),
                        SoundEvents.ITEM_SHIELD_BLOCK, SoundCategory.HOSTILE,
                        volume * 0.2f, pitch * 1.5f);
            }
            case PACK_TACTICS -> {
                world.playSound(null, mob.getX(), mob.getY(), mob.getZ(),
                        SoundEvents.ENTITY_WOLF_GROWL, SoundCategory.HOSTILE,
                        volume * 0.2f, pitch * 1.2f);
            }
            default -> {}
        }
    }

    public static void onPlayerProfileUpdated(ServerPlayerEntity player, String change) {
        if (!AdaptiveMobs.getConfig().isDebugMode()) return;

        player.sendMessage(
                Text.literal("[Debug] Profile updated: " + change).formatted(Formatting.DARK_GRAY),
                true
        );
    }

    public enum AdaptationType {
        COUNTER_MELEE("Countering melee attacks"),
        COUNTER_RANGED("Countering ranged attacks"),
        COUNTER_SHIELD("Countering shield usage"),
        COUNTER_JUMPCRIT("Countering jump crits"),
        AVOID_ENVIRONMENTAL("Avoiding environmental hazards"),
        PACK_TACTICS("Coordinating with pack"),
        SPEED_BOOST("Increased agility");

        private final String description;

        AdaptationType(String description) {
            this.description = description;
        }

        public String getDescription() {
            return description;
        }
    }
}
