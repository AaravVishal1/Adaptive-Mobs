package com.trast.adaptivemobs.scaling;

import com.trast.adaptivemobs.AdaptiveMobs;
import net.minecraft.entity.mob.MobEntity;
import net.minecraft.registry.RegistryKey;
import net.minecraft.server.network.ServerPlayerEntity;
import net.minecraft.world.World;
import net.minecraft.world.biome.Biome;

public class DifficultyScaling {

    public static double calculateLocationMultiplier(MobEntity mob, ServerPlayerEntity player) {
        if (!AdaptiveMobs.getConfig().isLocationScalingEnabled()) {
            return 1.0;
        }

        double multiplier = 1.0;

        multiplier *= getDepthMultiplier(player);

        multiplier *= getDimensionMultiplier(player);

        multiplier *= getBiomeMultiplier(player);

        multiplier *= getDistanceFromSpawnMultiplier(player);

        return Math.min(multiplier, AdaptiveMobs.getConfig().getMaxScalingMultiplier());
    }

    private static double getDepthMultiplier(ServerPlayerEntity player) {
        double y = player.getY();

        if (y < 0) {
            double depthFactor = Math.abs(y) / 64.0;
            return 1.0 + (depthFactor * 0.3);
        } else if (y < 40) {
            return 1.15;
        } else if (y < 60) {
            return 1.05;
        }

        return 1.0;
    }

    private static double getDimensionMultiplier(ServerPlayerEntity player) {
        RegistryKey<World> dimension = player.getWorld().getRegistryKey();

        if (dimension == World.NETHER) {
            return 1.2;
        } else if (dimension == World.END) {
            return 1.35;
        }

        return 1.0;
    }

    private static double getBiomeMultiplier(ServerPlayerEntity player) {
        Biome biome = player.getWorld().getBiome(player.getBlockPos()).value();

        float temperature = biome.getTemperature();

        if (temperature < 0.0f) {
            return 1.1;
        } else if (temperature > 1.5f) {
            return 1.1;
        }

        return 1.0;
    }

    private static double getDistanceFromSpawnMultiplier(ServerPlayerEntity player) {
        double spawnX = player.getWorld().getSpawnPos().getX();
        double spawnZ = player.getWorld().getSpawnPos().getZ();

        double distance = Math.sqrt(
                Math.pow(player.getX() - spawnX, 2) +
                Math.pow(player.getZ() - spawnZ, 2)
        );

        if (distance > 10000) {
            return 1.25;
        } else if (distance > 5000) {
            return 1.15;
        } else if (distance > 2000) {
            return 1.08;
        } else if (distance > 1000) {
            return 1.04;
        }

        return 1.0;
    }

    public static double getTimeOfDayMultiplier(ServerPlayerEntity player) {
        long time = player.getWorld().getTimeOfDay() % 24000;

        if (time >= 13000 && time <= 23000) {
            return 1.1;
        }

        return 1.0;
    }

    public static double getMoonPhaseMultiplier(ServerPlayerEntity player) {
        int moonPhase = player.getWorld().getMoonPhase();

        if (moonPhase == 0) {
            return 1.15;
        }

        return 1.0;
    }

    public static ScalingInfo getScalingInfo(MobEntity mob, ServerPlayerEntity player) {
        ScalingInfo info = new ScalingInfo();

        info.depthMultiplier = getDepthMultiplier(player);
        info.dimensionMultiplier = getDimensionMultiplier(player);
        info.biomeMultiplier = getBiomeMultiplier(player);
        info.distanceMultiplier = getDistanceFromSpawnMultiplier(player);
        info.timeMultiplier = getTimeOfDayMultiplier(player);
        info.moonMultiplier = getMoonPhaseMultiplier(player);
        info.totalMultiplier = calculateLocationMultiplier(mob, player);

        return info;
    }

    public static class ScalingInfo {
        public double depthMultiplier;
        public double dimensionMultiplier;
        public double biomeMultiplier;
        public double distanceMultiplier;
        public double timeMultiplier;
        public double moonMultiplier;
        public double totalMultiplier;

        @Override
        public String toString() {
            return String.format(
                    "Depth: %.2fx, Dimension: %.2fx, Biome: %.2fx, Distance: %.2fx, Time: %.2fx, Moon: %.2fx = Total: %.2fx",
                    depthMultiplier, dimensionMultiplier, biomeMultiplier,
                    distanceMultiplier, timeMultiplier, moonMultiplier, totalMultiplier
            );
        }
    }
}
