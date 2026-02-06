package com.trast.adaptivemobs;

import com.trast.adaptivemobs.commands.AdaptiveMobsCommands;
import com.trast.adaptivemobs.config.ModConfig;
import com.trast.adaptivemobs.events.CombatEventHandler;
import com.trast.adaptivemobs.tracking.AdvancedCombatAnalyzer;
import com.trast.adaptivemobs.tracking.CombatTracker;
import com.trast.adaptivemobs.adaptation.AdaptationManager;
import net.fabricmc.api.ModInitializer;
import net.fabricmc.fabric.api.command.v2.CommandRegistrationCallback;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerLifecycleEvents;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerTickEvents;
import net.fabricmc.fabric.api.networking.v1.ServerPlayConnectionEvents;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

public class AdaptiveMobs implements ModInitializer {
    public static final String MOD_ID = "adaptive-mobs";
    public static final Logger LOGGER = LoggerFactory.getLogger(MOD_ID);

    private static ModConfig config;
    private static CombatTracker combatTracker;
    private static AdaptationManager adaptationManager;
    private static AdvancedCombatAnalyzer combatAnalyzer;

    @Override
    public void onInitialize() {
        LOGGER.info("Initializing Adaptive Mobs...");

        config = ModConfig.load();
        combatTracker = new CombatTracker();
        adaptationManager = new AdaptationManager();
        combatAnalyzer = new AdvancedCombatAnalyzer();

        registerEvents();
        registerCommands();
        CombatEventHandler.register();

        LOGGER.info("Adaptive Mobs initialized successfully!");
    }

    private void registerCommands() {
        CommandRegistrationCallback.EVENT.register((dispatcher, registryAccess, environment) -> {
            AdaptiveMobsCommands.register(dispatcher);
        });
    }

    private void registerEvents() {
        ServerLifecycleEvents.SERVER_STARTED.register(server -> {
            LOGGER.info("Adaptive Mobs ready on server: {}", server.getName());
        });

        ServerLifecycleEvents.SERVER_STOPPING.register(server -> {
            combatTracker.saveAllProfiles();
            config.save();
        });

        ServerPlayConnectionEvents.JOIN.register((handler, sender, server) -> {
            combatTracker.loadOrCreateProfile(handler.getPlayer());
        });

        ServerPlayConnectionEvents.DISCONNECT.register((handler, server) -> {
            combatTracker.saveProfile(handler.getPlayer().getUuid());
        });

        ServerTickEvents.END_SERVER_TICK.register(server -> {
            if (server.getTicks() % 20 == 0) {
                combatTracker.tickDecay();
            }

            if (server.getTicks() % 200 == 0) {
                adaptationManager.getPackTacticsManager().cleanup();
                combatAnalyzer.cleanup();
            }
        });
    }

    public static ModConfig getConfig() {
        return config;
    }

    public static CombatTracker getCombatTracker() {
        return combatTracker;
    }

    public static AdaptationManager getAdaptationManager() {
        return adaptationManager;
    }

    public static AdvancedCombatAnalyzer getCombatAnalyzer() {
        return combatAnalyzer;
    }
}
