package org.ssnify.fishingbutbetter.hooks;

import me.clip.placeholderapi.expansion.PlaceholderExpansion;
import org.bukkit.Bukkit;
import org.bukkit.OfflinePlayer;
import org.jetbrains.annotations.NotNull;
import org.ssnify.fishingbutbetter.FishingButBetter;
import org.ssnify.fishingbutbetter.gui.FishingGUI;
import org.ssnify.fishingbutbetter.managers.FishingLevelManager;

import java.util.List;
import java.util.Map;
import java.util.UUID;

public class FishingPlaceholders extends PlaceholderExpansion {

    private final FishingButBetter plugin;

    public FishingPlaceholders(FishingButBetter plugin) {
        this.plugin = plugin;
    }

    @Override
    public @NotNull String getIdentifier() {
        return "fishingbutbetter";
    }

    @Override
    public @NotNull String getAuthor() {
        return "ssnify";
    }

    @Override
    public @NotNull String getVersion() {
        return plugin.getDescription().getVersion();
    }

    @Override
    public boolean persist() {
        return true;
    }

    @Override
    public String onRequest(OfflinePlayer player, @NotNull String params) {
        FishingLevelManager lvl = plugin.getLevelManager();
        if (lvl == null) {
            return "";
        }

        if (player != null) {
            UUID uuid = player.getUniqueId();
            int level = lvl.getLevel(uuid);
            int xp = lvl.getXp(uuid);

            switch (params.toLowerCase()) {
                case "level" -> {
                    return String.valueOf(level);
                }
                case "xp" -> {
                    return String.valueOf(xp);
                }
                case "xp_formatted" -> {
                    return FishingGUI.rankColor(level) + formatNumber(xp);
                }
                case "xp_next" -> {
                    return String.valueOf(lvl.getXpForNextLevel(uuid));
                }
                case "rank" -> {
                    return FishingGUI.rankLabel(level);
                }
                case "max_level" -> {
                    return String.valueOf(lvl.getMaxLevel());
                }
            }
        }

        // Leaderboard placeholders: top_name_1, top_level_1, top_xp_1
        if (params.toLowerCase().startsWith("top_")) {
            String[] parts = params.split("_");
            if (parts.length >= 3) {
                String type = parts[1];
                try {
                    int rank = Integer.parseInt(parts[2]) - 1;
                    List<Map.Entry<UUID, Integer>> lb = lvl.getLeaderboard();
                    if (rank >= 0 && rank < lb.size()) {
                        Map.Entry<UUID, Integer> entry = lb.get(rank);
                        if (type.equalsIgnoreCase("name")) {
                            OfflinePlayer op = Bukkit.getOfflinePlayer(entry.getKey());
                            return op.getName() != null ? op.getName() : "Unknown";
                        } else if (type.equalsIgnoreCase("level")) {
                            return String.valueOf(lvl.getLevel(entry.getKey()));
                        } else if (type.equalsIgnoreCase("xp")) {
                            return String.valueOf(entry.getValue());
                        }
                    } else {
                        return "---";
                    }
                } catch (NumberFormatException ignored) {
                }
            }
        }

        return null;
    }

    private String formatNumber(int val) {
        if (val >= 1_000_000) return String.format("%.1fM", val / 1_000_000.0);
        if (val >= 1_000) return String.format("%.1fK", val / 1_000.0);
        return String.valueOf(val);
    }
}
