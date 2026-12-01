package org.ssnify.fishingbutbetter.managers;

import org.bukkit.Bukkit;
import org.bukkit.Material;
import org.bukkit.NamespacedKey;
import org.bukkit.inventory.ShapedRecipe;
import org.ssnify.fishingbutbetter.FishingButBetter;
import org.ssnify.fishingbutbetter.baits.BaitType;
import org.ssnify.fishingbutbetter.rods.FishingRodType;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;

public class CraftingManager {

    private final FishingButBetter plugin;
    private final List<NamespacedKey> registeredKeys = new ArrayList<>();

    public CraftingManager(FishingButBetter plugin) {
        this.plugin = plugin;
    }

    public void registerRecipes() {
        unregisterRecipes();

        // Register custom rod recipes
        for (FishingRodType rod : FishingRodType.getAll()) {
            List<String> shape = rod.getRecipeShape();
            Map<Character, Material> ingredients = rod.getRecipeIngredients();
            if (shape == null || shape.isEmpty() || ingredients == null || ingredients.isEmpty()) {
                continue;
            }

            try {
                NamespacedKey key = new NamespacedKey(plugin, "rod_" + rod.getId().toLowerCase());
                Bukkit.removeRecipe(key);
                ShapedRecipe recipe = new ShapedRecipe(key, rod.build());
                recipe.shape(shape.toArray(new String[0]));
                for (Map.Entry<Character, Material> entry : ingredients.entrySet()) {
                    recipe.setIngredient(entry.getKey(), entry.getValue());
                }
                Bukkit.addRecipe(recipe);
                registeredKeys.add(key);
            } catch (Exception e) {
                plugin.getLogger().warning("[FishingButBetter] Failed to register recipe for rod " + rod.getId() + ": " + e.getMessage());
            }
        }

        // Register custom bait recipes
        for (BaitType bait : BaitType.getAll()) {
            List<String> shape = bait.getRecipeShape();
            Map<Character, Material> ingredients = bait.getRecipeIngredients();
            if (shape == null || shape.isEmpty() || ingredients == null || ingredients.isEmpty()) {
                continue;
            }

            try {
                NamespacedKey key = new NamespacedKey(plugin, "bait_" + bait.getId().toLowerCase());
                Bukkit.removeRecipe(key);
                // Crafting gives 4 baits per recipe
                ShapedRecipe recipe = new ShapedRecipe(key, bait.build(4));
                recipe.shape(shape.toArray(new String[0]));
                for (Map.Entry<Character, Material> entry : ingredients.entrySet()) {
                    recipe.setIngredient(entry.getKey(), entry.getValue());
                }
                Bukkit.addRecipe(recipe);
                registeredKeys.add(key);
            } catch (Exception e) {
                plugin.getLogger().warning("[FishingButBetter] Failed to register recipe for bait " + bait.getId() + ": " + e.getMessage());
            }
        }

        plugin.getLogger().info("[FishingButBetter] Registered " + registeredKeys.size() + " custom crafting recipes.");
    }

    public void unregisterRecipes() {
        for (NamespacedKey key : registeredKeys) {
            try {
                Bukkit.removeRecipe(key);
            } catch (Exception ignored) {
            }
        }
        registeredKeys.clear();
    }
}
