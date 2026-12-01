package org.ssnify.fishingbutbetter.gui;

import java.util.HashMap;
import java.util.Map;
import java.util.UUID;

import org.bukkit.ChatColor;
import org.bukkit.entity.HumanEntity;
import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.Listener;
import org.bukkit.event.inventory.InventoryClickEvent;
import org.bukkit.event.inventory.InventoryCloseEvent;
import org.bukkit.event.inventory.InventoryDragEvent;
import org.bukkit.event.inventory.InventoryOpenEvent;
import org.bukkit.inventory.ItemStack;
import org.bukkit.inventory.meta.ItemMeta;
import org.ssnify.fishingbutbetter.FishingButBetter;

public class GUIListener implements Listener {

    private static final String S_MAIN = ChatColor.stripColor("\u00a73\u00a7l\u2726 Fishing Menu \u2726");
    private static final String S_LEVEL = ChatColor.stripColor("\u00a73\u00a7lFishing Levels");
    private static final String S_CREATURES = ChatColor.stripColor(CreaturesGUI.TITLE_BASE);
    private static final String S_GUIDE = ChatColor.stripColor("\u00a7e\u00a7l\u2726 Fishing Guide \u2726");
    private final Map<UUID, String> openGUIs = new HashMap<>();
    private final FishingButBetter plugin;

    public GUIListener(FishingButBetter plugin) {
        this.plugin = plugin;
    }

    @EventHandler
    public void onInventoryOpen(InventoryOpenEvent e) {
        HumanEntity humanEntity = e.getPlayer();
        if (!(humanEntity instanceof Player player)) {
            return;
        }
        String stripped = ChatColor.stripColor(e.getView().getTitle());
        String type = this.resolveType(stripped);
        if (type != null) {
            this.openGUIs.put(player.getUniqueId(), type);
        }
    }

    @EventHandler
    public void onInventoryClose(InventoryCloseEvent e) {
        this.openGUIs.remove(e.getPlayer().getUniqueId());
    }

    @EventHandler
    public void onInventoryClick(InventoryClickEvent e) {
        HumanEntity humanEntity = e.getWhoClicked();
        if (!(humanEntity instanceof Player player)) {
            return;
        }
        String type = this.openGUIs.get(player.getUniqueId());
        if (type == null) {
            return;
        }
        e.setCancelled(true);
        if (e.getCurrentItem() == null) {
            return;
        }
        ItemMeta meta = e.getCurrentItem().getItemMeta();
        if (meta == null) {
            return;
        }
        String name = ChatColor.stripColor(meta.getDisplayName());
        switch (type) {
            case "MAIN" -> {
                if (e.getSlot() == 18) {
                    player.closeInventory();
                } else if (e.getSlot() == 10) {
                    FishingLevelGUI.open(player);
                } else if (e.getSlot() == 13) {
                    CreaturesGUI.open(player);
                } else if (e.getSlot() == 26) {
                    FishingGuideGUI.open(player);
                }
            }
            case "LEVEL" -> {
                if (name.contains("Close")) {
                    player.closeInventory();
                    break;
                }
                int page = this.readPage(e.getCurrentItem());
                if (page < 0) {
                    break;
                }
                FishingLevelGUI.open(player, page);
            }
            case "CREATURES" -> {
                if (name.contains("Close")) {
                    player.closeInventory();
                    break;
                }
                int page = this.readPage(e.getCurrentItem());
                if (page < 0) {
                    break;
                }
                CreaturesGUI.open(player, page);
            }
            case "GUIDE" -> {
                if (name.contains("Close")) {
                    player.closeInventory();
                } else if (name.contains("Back")) {
                    new FishingGUI(this.plugin).open(player);
                }
            }
        }
    }

    @EventHandler
    public void onInventoryDrag(InventoryDragEvent e) {
        HumanEntity humanEntity = e.getWhoClicked();
        if (!(humanEntity instanceof Player player)) {
            return;
        }
        if (this.openGUIs.containsKey(player.getUniqueId())) {
            e.setCancelled(true);
        }
    }

    private String resolveType(String stripped) {
        if (stripped.equals(S_MAIN)) {
            return "MAIN";
        }
        if (stripped.startsWith(S_LEVEL)) {
            return "LEVEL";
        }
        if (stripped.startsWith(S_CREATURES)) {
            return "CREATURES";
        }
        if (stripped.equals(S_GUIDE)) {
            return "GUIDE";
        }
        return null;
    }

    private int readPage(ItemStack item) {
        if (item == null) {
            return -1;
        }
        ItemMeta m = item.getItemMeta();
        if (m == null || !m.hasLore()) {
            return -1;
        }
        for (String line : m.getLore()) {
            String s = ChatColor.stripColor(line);
            if (!s.startsWith("page:")) {
                continue;
            }
            try {
                return Integer.parseInt(s.substring(5));
            } catch (NumberFormatException ignored) {
            }
        }
        return -1;
    }
}
