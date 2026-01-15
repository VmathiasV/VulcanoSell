package net.mathias.vulcanoSell;

import net.milkbowl.vault.economy.Economy;
import org.bukkit.Bukkit;
import org.bukkit.ChatColor;
import org.bukkit.Material;
import org.bukkit.configuration.file.FileConfiguration;
import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.Listener;
import org.bukkit.event.inventory.InventoryCloseEvent;
import org.bukkit.inventory.Inventory;
import org.bukkit.inventory.ItemStack;
import org.bukkit.plugin.RegisteredServiceProvider;
import org.bukkit.plugin.java.JavaPlugin;
import org.bukkit.Material;
import org.bukkit.command.Command;
import org.bukkit.command.CommandSender;

import java.util.HashMap;
import java.util.Locale;

public class SellPlugin extends JavaPlugin implements Listener {

    private static SellPlugin instance;
    private Economy economy;

    @Override
    public void onEnable() {
        instance = this;

        if (!setupEconomy()) {
            getLogger().severe("Kein Economy-Plugin gefunden! (Vault + EssentialsX benötigt)");
            getServer().getPluginManager().disablePlugin(this);
            return;
        }

        saveDefaultConfig();

        if (getCommand("sell") != null) {
            getCommand("sell").setExecutor(new SellCommand(this));
        } else {
            getLogger().severe("Command /sell nicht in plugin.yml gefunden!");
        }

        Bukkit.getPluginManager().registerEvents(this, this);

        getLogger().info("VulcanoSell wurde aktiviert.");
    }

    @Override
    public void onDisable() {
        getLogger().info("VulcanoSell wurde deaktiviert.");
    }

    public static SellPlugin getInstance() {
        return instance;
    }

    public Economy getEconomy() {
        return economy;
    }

    public String color(String input) {
        return ChatColor.translateAlternateColorCodes('&', input);
    }

    public String getMessage(String path) {
        FileConfiguration cfg = getConfig();
        String prefix = cfg.getString("messages.prefix", "");
        String msg = cfg.getString(path, "");
        return color(prefix + msg);
    }

    private boolean setupEconomy() {
        if (getServer().getPluginManager().getPlugin("Vault") == null) {
            return false;
        }
        RegisteredServiceProvider<Economy> rsp = getServer()
                .getServicesManager()
                .getRegistration(Economy.class);
        if (rsp == null) {
            return false;
        }
        economy = rsp.getProvider();
        return economy != null;
    }

    public int generateAllItemPrices() {
        FileConfiguration cfg = getConfig();
        int added = 0;

        for (Material mat : Material.values()) {
            if (!mat.isItem()) {
                continue;
            }

            String key = "prices." + mat.name();
            if (!cfg.contains(key)) {
                cfg.set(key, 0.0);
                added++;
            }
        }

        saveConfig();
        return added;
    }
    public Inventory createSellInventory(Player player) {
        String title = color("&6&lVulcano&f&lSMP &7· &a&lSell");
        return Bukkit.createInventory(new SellInventoryHolder(), 6 * 9, title);
    }

    @EventHandler
    public void onInventoryClose(InventoryCloseEvent event) {
        if (!(event.getInventory().getHolder() instanceof SellInventoryHolder)) {
            return;
        }

        Inventory inv = event.getInventory();
        Player player = (Player) event.getPlayer();

        double total = 0.0;
        int unsellableCount = 0;

        FileConfiguration cfg = getConfig();

        for (ItemStack item : inv.getContents()) {
            if (item == null || item.getType() == Material.AIR) {
                continue;
            }

            String key = "prices." + item.getType().name();
            if (!cfg.contains(key) || cfg.getDouble(key) <= 0) {
                HashMap<Integer, ItemStack> leftover = player.getInventory().addItem(item.clone());
                leftover.values().forEach(left ->
                        player.getWorld().dropItemNaturally(player.getLocation(), left)
                );
                unsellableCount += item.getAmount();
                continue;
            }

            double pricePer = cfg.getDouble(key);
            total += pricePer * item.getAmount();
        }

        inv.clear();

        if (unsellableCount > 0) {
            String msg = getMessage("messages.unsellable_return")
                    .replace("%count%", String.valueOf(unsellableCount));
            player.sendMessage(msg);
        }

        if (total > 0) {
            economy.depositPlayer(player, total);
            String amountStr = String.format(Locale.GERMANY, "%.2f", total);
            String msg = getMessage("messages.sold")
                    .replace("%amount%", amountStr);
            player.sendMessage(msg);
        } else {
            player.sendMessage(getMessage("messages.nothing_sold"));
        }
    }
}
