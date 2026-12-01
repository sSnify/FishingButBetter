package org.ssnify.fishingbutbetter.seacreature;

import java.util.UUID;
import java.util.logging.Logger;

import org.bukkit.Bukkit;
import org.bukkit.Material;
import org.bukkit.inventory.ItemStack;
import org.bukkit.inventory.meta.SkullMeta;

import com.destroystokyo.paper.profile.PlayerProfile;
import com.destroystokyo.paper.profile.ProfileProperty;

/**
 * Builds custom-textured player heads from a "head database" style base64
 * texture value (the kind copy/pasted from sites like minecraft-heads.com).
 *
 * Uses Paper's PlayerProfile API. This requires compiling against
 * paper-api (not spigot-api) - see the pom.xml note.
 */
public final class HeadTextureUtil {

    private HeadTextureUtil() {
    }

    /**
     * @param base64Texture the raw "texture value" string (base64-encoded
     *                       JSON containing a skin URL), copied directly
     *                       from a head database site.
     * @return a PLAYER_HEAD ItemStack with that skin applied, or null if it
     *         couldn't be applied (caller should fall back to a default icon).
     */
    public static ItemStack createHead(String base64Texture, Logger logger) {
        if (base64Texture == null || base64Texture.isBlank()) {
            return null;
        }
        try {
            ItemStack head = new ItemStack(Material.PLAYER_HEAD);
            SkullMeta meta = (SkullMeta) head.getItemMeta();
            if (meta == null) {
                return null;
            }

            PlayerProfile profile = Bukkit.createProfile(UUID.randomUUID());
            profile.setProperty(new ProfileProperty("textures", base64Texture));
            meta.setPlayerProfile(profile);
            head.setItemMeta(meta);
            return head;
        } catch (Exception e) {
            logger.warning("[FishingButBetter] Failed to build custom head from head-texture value: " + e.getMessage());
            return null;
        }
    }
}
