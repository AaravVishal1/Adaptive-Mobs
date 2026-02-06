package com.trast.adaptivemobs.config;

import com.google.gson.Gson;
import com.google.gson.GsonBuilder;
import com.trast.adaptivemobs.AdaptiveMobs;
import net.fabricmc.loader.api.FabricLoader;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;

public class ModConfig {
    private static final Gson GSON = new GsonBuilder().setPrettyPrinting().create();
    private static final Path CONFIG_PATH = FabricLoader.getInstance().getConfigDir().resolve("adaptive-mobs.json");

    private boolean enabled = true;
    private boolean debugMode = false;

    private boolean zombieAdaptationEnabled = true;
    private boolean skeletonAdaptationEnabled = true;
    private boolean creeperAdaptationEnabled = true;
    private boolean spiderAdaptationEnabled = true;
    private boolean endermanAdaptationEnabled = true;
    private boolean witchAdaptationEnabled = true;
    private boolean pillagerAdaptationEnabled = true;
    private boolean vindicatorAdaptationEnabled = true;
    private boolean blazeAdaptationEnabled = true;
    private boolean ghastAdaptationEnabled = true;
    private boolean phantomAdaptationEnabled = true;
    private boolean guardianAdaptationEnabled = true;

    private double adaptationStrength = 1.0;
    private double learningSpeed = 0.1;
    private double decayRate = 0.005;

    private int profileHistorySize = 100;
    private int minActionsForAdaptation = 10;

    private double meleeThreshold = 0.6;
    private double rangedThreshold = 0.6;
    private double shieldThreshold = 0.4;
    private double jumpCritThreshold = 0.3;
    private double environmentalKillThreshold = 0.2;

    private int maxAdaptationLevel = 3;
    private int adaptationCooldownTicks = 100;

    private boolean packTacticsEnabled = true;
    private int minPackSize = 2;
    private int maxPackSize = 6;
    private double packRange = 16.0;

    private boolean visualFeedbackEnabled = true;
    private boolean audioFeedbackEnabled = true;
    private double feedbackVolume = 0.3;

    private boolean locationScalingEnabled = true;
    private double maxScalingMultiplier = 1.5;

    private boolean timeScalingEnabled = true;
    private boolean moonPhaseScalingEnabled = true;

    public static ModConfig load() {
        if (Files.exists(CONFIG_PATH)) {
            try {
                String json = Files.readString(CONFIG_PATH);
                ModConfig config = GSON.fromJson(json, ModConfig.class);
                if (config != null) {
                    config.save();
                    return config;
                }
            } catch (IOException e) {
                AdaptiveMobs.LOGGER.error("Failed to load config, using defaults", e);
            }
        }
        ModConfig config = new ModConfig();
        config.save();
        return config;
    }

    public void save() {
        try {
            Files.createDirectories(CONFIG_PATH.getParent());
            Files.writeString(CONFIG_PATH, GSON.toJson(this));
        } catch (IOException e) {
            AdaptiveMobs.LOGGER.error("Failed to save config", e);
        }
    }

    public boolean isEnabled() {
        return enabled;
    }

    public void setEnabled(boolean enabled) {
        this.enabled = enabled;
        save();
    }

    public boolean isDebugMode() {
        return debugMode;
    }

    public void setDebugMode(boolean debugMode) {
        this.debugMode = debugMode;
        save();
    }

    public boolean isZombieAdaptationEnabled() {
        return zombieAdaptationEnabled;
    }

    public boolean isSkeletonAdaptationEnabled() {
        return skeletonAdaptationEnabled;
    }

    public boolean isCreeperAdaptationEnabled() {
        return creeperAdaptationEnabled;
    }

    public boolean isSpiderAdaptationEnabled() {
        return spiderAdaptationEnabled;
    }

    public boolean isEndermanAdaptationEnabled() {
        return endermanAdaptationEnabled;
    }

    public boolean isWitchAdaptationEnabled() {
        return witchAdaptationEnabled;
    }

    public boolean isPillagerAdaptationEnabled() {
        return pillagerAdaptationEnabled;
    }

    public boolean isVindicatorAdaptationEnabled() {
        return vindicatorAdaptationEnabled;
    }

    public boolean isBlazeAdaptationEnabled() {
        return blazeAdaptationEnabled;
    }

    public boolean isGhastAdaptationEnabled() {
        return ghastAdaptationEnabled;
    }

    public boolean isPhantomAdaptationEnabled() {
        return phantomAdaptationEnabled;
    }

    public boolean isGuardianAdaptationEnabled() {
        return guardianAdaptationEnabled;
    }

    public double getAdaptationStrength() {
        return adaptationStrength;
    }

    public double getLearningSpeed() {
        return learningSpeed;
    }

    public double getDecayRate() {
        return decayRate;
    }

    public int getProfileHistorySize() {
        return profileHistorySize;
    }

    public int getMinActionsForAdaptation() {
        return minActionsForAdaptation;
    }

    public double getMeleeThreshold() {
        return meleeThreshold;
    }

    public double getRangedThreshold() {
        return rangedThreshold;
    }

    public double getShieldThreshold() {
        return shieldThreshold;
    }

    public double getJumpCritThreshold() {
        return jumpCritThreshold;
    }

    public double getEnvironmentalKillThreshold() {
        return environmentalKillThreshold;
    }

    public int getMaxAdaptationLevel() {
        return maxAdaptationLevel;
    }

    public int getAdaptationCooldownTicks() {
        return adaptationCooldownTicks;
    }

    public boolean isPackTacticsEnabled() {
        return packTacticsEnabled;
    }

    public int getMinPackSize() {
        return minPackSize;
    }

    public int getMaxPackSize() {
        return maxPackSize;
    }

    public double getPackRange() {
        return packRange;
    }

    public boolean isVisualFeedbackEnabled() {
        return visualFeedbackEnabled;
    }

    public boolean isAudioFeedbackEnabled() {
        return audioFeedbackEnabled;
    }

    public double getFeedbackVolume() {
        return feedbackVolume;
    }

    public boolean isLocationScalingEnabled() {
        return locationScalingEnabled;
    }

    public double getMaxScalingMultiplier() {
        return maxScalingMultiplier;
    }

    public boolean isTimeScalingEnabled() {
        return timeScalingEnabled;
    }

    public boolean isMoonPhaseScalingEnabled() {
        return moonPhaseScalingEnabled;
    }
}
