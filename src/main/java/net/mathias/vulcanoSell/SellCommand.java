package net.mathias.vulcanoSell;

import org.bukkit.command.Command;
import org.bukkit.command.CommandExecutor;
import org.bukkit.command.CommandSender;
import org.bukkit.entity.Player;
import org.bukkit.inventory.Inventory;

public class SellCommand implements CommandExecutor {

    private final SellPlugin plugin;

    public SellCommand(SellPlugin plugin) {
        this.plugin = plugin;
    }

    public boolean onCommand(CommandSender sender, Command command, String label, String[] args) {


        if (args.length > 0 && args[0].equalsIgnoreCase("genconfig")) {
            if (!sender.isOp() && !sender.hasPermission("vulcanosmp.sell.admin")) {
                sender.sendMessage("§cDafür hast du keine Rechte.");
                return true;
            }

            int added = plugin.generateAllItemPrices();
            sender.sendMessage("§aEs wurden §e" + added + "§a neue Preiseinträge in der config.yml erzeugt.");
            sender.sendMessage("§7Passe jetzt die Werte unter 'prices:' nach Wunsch an.");
            return true;
        }


        if (!(sender instanceof Player)) {
            sender.sendMessage(plugin.getMessage("messages.only_player"));
            return true;
        }

        Player player = (Player) sender;

        if (!player.hasPermission("vulcanosmp.sell")) {
            player.sendMessage("§cDafür hast du keine Rechte.");
            return true;
        }

        Inventory inv = plugin.createSellInventory(player);
        player.openInventory(inv);
        player.sendMessage(plugin.getMessage("messages.opening"));
        return true;
    }
}
