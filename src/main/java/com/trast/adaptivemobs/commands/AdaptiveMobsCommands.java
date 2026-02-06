package com.trast.adaptivemobs.commands;

import com.mojang.brigadier.CommandDispatcher;
import com.mojang.brigadier.arguments.StringArgumentType;
import com.trast.adaptivemobs.AdaptiveMobs;
import com.trast.adaptivemobs.tracking.PlayerCombatProfile;
import net.minecraft.server.command.CommandManager;
import net.minecraft.server.command.ServerCommandSource;
import net.minecraft.server.network.ServerPlayerEntity;
import net.minecraft.text.Text;
import net.minecraft.util.Formatting;

public class AdaptiveMobsCommands {

    public static void register(CommandDispatcher<ServerCommandSource> dispatcher) {
        dispatcher.register(CommandManager.literal("adaptivemobs")
                .then(CommandManager.literal("profile")
                        .executes(context -> showProfile(context.getSource())))
                .then(CommandManager.literal("stats")
                        .executes(context -> showDetailedStats(context.getSource())))
                .then(CommandManager.literal("reset")
                        .executes(context -> resetProfile(context.getSource())))
                .then(CommandManager.literal("debug")
                        .requires(source -> source.hasPermissionLevel(2))
                        .executes(context -> toggleDebug(context.getSource())))
                .then(CommandManager.literal("toggle")
                        .requires(source -> source.hasPermissionLevel(2))
                        .executes(context -> toggleMod(context.getSource())))
                .then(CommandManager.literal("help")
                        .executes(context -> showHelp(context.getSource())))
        );

        dispatcher.register(CommandManager.literal("am")
                .redirect(dispatcher.getRoot().getChild("adaptivemobs")));
    }

    private static int showProfile(ServerCommandSource source) {
        if (!(source.getEntity() instanceof ServerPlayerEntity player)) {
            source.sendError(Text.literal("This command can only be used by players"));
            return 0;
        }

        PlayerCombatProfile profile = AdaptiveMobs.getCombatTracker().getProfile(player);

        source.sendFeedback(() -> Text.literal("=== Combat Profile ===").formatted(Formatting.GOLD), false);
        source.sendFeedback(() -> Text.literal("Total Actions: ").formatted(Formatting.GRAY)
                .append(Text.literal(String.valueOf(profile.getTotalActions())).formatted(Formatting.WHITE)), false);

        String combatStyle = determineCombatStyle(profile);
        source.sendFeedback(() -> Text.literal("Combat Style: ").formatted(Formatting.GRAY)
                .append(Text.literal(combatStyle).formatted(Formatting.AQUA)), false);

        source.sendFeedback(() -> Text.literal("Movement: ").formatted(Formatting.GRAY)
                .append(Text.literal(profile.getDominantMovementPattern().name()).formatted(Formatting.GREEN)), false);

        if (profile.hasEnoughData()) {
            source.sendFeedback(() -> Text.literal("Status: ").formatted(Formatting.GRAY)
                    .append(Text.literal("Mobs are adapting to you!").formatted(Formatting.RED)), false);
        } else {
            int remaining = AdaptiveMobs.getConfig().getMinActionsForAdaptation() - profile.getTotalActions();
            source.sendFeedback(() -> Text.literal("Status: ").formatted(Formatting.GRAY)
                    .append(Text.literal(remaining + " more actions until adaptation").formatted(Formatting.YELLOW)), false);
        }

        return 1;
    }

    private static int showDetailedStats(ServerCommandSource source) {
        if (!(source.getEntity() instanceof ServerPlayerEntity player)) {
            source.sendError(Text.literal("This command can only be used by players"));
            return 0;
        }

        PlayerCombatProfile profile = AdaptiveMobs.getCombatTracker().getProfile(player);

        source.sendFeedback(() -> Text.literal("=== Detailed Combat Stats ===").formatted(Formatting.GOLD), false);

        source.sendFeedback(() -> Text.literal(""), false);
        source.sendFeedback(() -> Text.literal("Attack Preferences:").formatted(Formatting.YELLOW), false);
        source.sendFeedback(() -> formatStat("Melee", profile.getMeleeRatio(), AdaptiveMobs.getConfig().getMeleeThreshold()), false);
        source.sendFeedback(() -> formatStat("Ranged", profile.getRangedRatio(), AdaptiveMobs.getConfig().getRangedThreshold()), false);

        source.sendFeedback(() -> Text.literal(""), false);
        source.sendFeedback(() -> Text.literal("Techniques:").formatted(Formatting.YELLOW), false);
        source.sendFeedback(() -> formatStat("Shield Usage", profile.getShieldUsageRatio(), AdaptiveMobs.getConfig().getShieldThreshold()), false);
        source.sendFeedback(() -> formatStat("Jump Crits", profile.getJumpCritRatio(), AdaptiveMobs.getConfig().getJumpCritThreshold()), false);
        source.sendFeedback(() -> formatStat("Env. Kills", profile.getEnvironmentalKillRatio(), AdaptiveMobs.getConfig().getEnvironmentalKillThreshold()), false);

        if (profile.hasEnoughData()) {
            source.sendFeedback(() -> Text.literal(""), false);
            source.sendFeedback(() -> Text.literal("Active Adaptations:").formatted(Formatting.RED), false);

            if (profile.prefersMelee()) {
                source.sendFeedback(() -> Text.literal("  - Mobs counter melee attacks").formatted(Formatting.GRAY), false);
            }
            if (profile.prefersRanged()) {
                source.sendFeedback(() -> Text.literal("  - Mobs counter ranged attacks").formatted(Formatting.GRAY), false);
            }
            if (profile.usesShieldFrequently()) {
                source.sendFeedback(() -> Text.literal("  - Mobs counter shield blocking").formatted(Formatting.GRAY), false);
            }
            if (profile.usesJumpCritsFrequently()) {
                source.sendFeedback(() -> Text.literal("  - Mobs counter jump crits").formatted(Formatting.GRAY), false);
            }
            if (profile.usesEnvironmentalKills()) {
                source.sendFeedback(() -> Text.literal("  - Mobs avoid environmental hazards").formatted(Formatting.GRAY), false);
            }
        }

        return 1;
    }

    private static Text formatStat(String name, double value, double threshold) {
        int percent = (int) (value * 100);
        int thresholdPercent = (int) (threshold * 100);

        Formatting color;
        String indicator;

        if (value >= threshold) {
            color = Formatting.RED;
            indicator = " [ACTIVE]";
        } else if (value >= threshold * 0.7) {
            color = Formatting.YELLOW;
            indicator = " [NEAR]";
        } else {
            color = Formatting.GREEN;
            indicator = "";
        }

        return Text.literal("  " + name + ": ").formatted(Formatting.GRAY)
                .append(Text.literal(percent + "%").formatted(color))
                .append(Text.literal(" / " + thresholdPercent + "%").formatted(Formatting.DARK_GRAY))
                .append(Text.literal(indicator).formatted(color));
    }

    private static int resetProfile(ServerCommandSource source) {
        if (!(source.getEntity() instanceof ServerPlayerEntity player)) {
            source.sendError(Text.literal("This command can only be used by players"));
            return 0;
        }

        AdaptiveMobs.getCombatTracker().resetProfile(player.getUuid());

        source.sendFeedback(() -> Text.literal("Your combat profile has been reset!")
                .formatted(Formatting.GREEN), false);
        source.sendFeedback(() -> Text.literal("Mobs will no longer adapt until you build up new combat data.")
                .formatted(Formatting.GRAY), false);

        return 1;
    }

    private static int toggleDebug(ServerCommandSource source) {
        boolean newState = !AdaptiveMobs.getConfig().isDebugMode();
        AdaptiveMobs.getConfig().setDebugMode(newState);

        source.sendFeedback(() -> Text.literal("Debug mode: " + (newState ? "ENABLED" : "DISABLED"))
                .formatted(newState ? Formatting.GREEN : Formatting.RED), true);

        return 1;
    }

    private static int toggleMod(ServerCommandSource source) {
        boolean newState = !AdaptiveMobs.getConfig().isEnabled();
        AdaptiveMobs.getConfig().setEnabled(newState);

        source.sendFeedback(() -> Text.literal("Adaptive Mobs: " + (newState ? "ENABLED" : "DISABLED"))
                .formatted(newState ? Formatting.GREEN : Formatting.RED), true);

        return 1;
    }

    private static int showHelp(ServerCommandSource source) {
        source.sendFeedback(() -> Text.literal("=== Adaptive Mobs Commands ===").formatted(Formatting.GOLD), false);
        source.sendFeedback(() -> Text.literal("/am profile").formatted(Formatting.AQUA)
                .append(Text.literal(" - View your combat profile summary").formatted(Formatting.GRAY)), false);
        source.sendFeedback(() -> Text.literal("/am stats").formatted(Formatting.AQUA)
                .append(Text.literal(" - View detailed combat statistics").formatted(Formatting.GRAY)), false);
        source.sendFeedback(() -> Text.literal("/am reset").formatted(Formatting.AQUA)
                .append(Text.literal(" - Reset your combat profile").formatted(Formatting.GRAY)), false);
        source.sendFeedback(() -> Text.literal("/am toggle").formatted(Formatting.AQUA)
                .append(Text.literal(" - Toggle mod on/off (OP only)").formatted(Formatting.GRAY)), false);
        source.sendFeedback(() -> Text.literal("/am debug").formatted(Formatting.AQUA)
                .append(Text.literal(" - Toggle debug mode (OP only)").formatted(Formatting.GRAY)), false);

        return 1;
    }

    private static String determineCombatStyle(PlayerCombatProfile profile) {
        if (profile.getMeleeRatio() > 0.7) {
            if (profile.usesJumpCritsFrequently()) {
                return "Aggressive Melee (Crit-focused)";
            } else if (profile.usesShieldFrequently()) {
                return "Defensive Melee (Shield-tank)";
            }
            return "Pure Melee";
        } else if (profile.getRangedRatio() > 0.7) {
            if (profile.getDominantMovementPattern() == PlayerCombatProfile.MovementPattern.KITING) {
                return "Kiting Archer";
            }
            return "Ranged Specialist";
        } else if (profile.getMeleeRatio() > 0.4 && profile.getRangedRatio() > 0.4) {
            return "Hybrid Fighter";
        } else if (profile.usesEnvironmentalKills()) {
            return "Tactical (Environmental)";
        }

        return "Developing...";
    }
}
