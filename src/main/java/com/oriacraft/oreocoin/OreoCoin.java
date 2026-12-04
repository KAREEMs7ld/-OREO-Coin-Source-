package com.oriacraft.oreocoin;

import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.format.NamedTextColor;
import org.bukkit.Bukkit;
import org.bukkit.Material;
import org.bukkit.NamespacedKey;
import org.bukkit.command.Command;
import org.bukkit.command.CommandSender;
import org.bukkit.entity.Player;
import org.bukkit.inventory.ItemStack;
import org.bukkit.inventory.RecipeChoice;
import org.bukkit.inventory.ShapedRecipe;
import org.bukkit.inventory.meta.ItemMeta;
import org.bukkit.persistence.PersistentDataType;
import org.bukkit.plugin.java.JavaPlugin;

import org.bukkit.command.TabCompleter;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;

public final class OreoCoin extends JavaPlugin implements TabCompleter {
    private NamespacedKey coinTypeKey;
    private NamespacedKey partRecipeKey;
    private NamespacedKey oreoRecipeKey;

    @Override
    public void onEnable() {
        coinTypeKey = new NamespacedKey(this, "coin_type");
        partRecipeKey = new NamespacedKey(this, "part_of_coin_recipe");
        oreoRecipeKey = new NamespacedKey(this, "oreo_coin_recipe");

        registerRecipes();
        if (getCommand("coins") != null) getCommand("coins").setTabCompleter(this);
        getLogger().info("OREO Coins enabled!");
    }

    private ItemStack createCoin(String type, int amount) {
        ItemStack item = new ItemStack(Material.PAPER, amount);
        ItemMeta meta = item.getItemMeta();

        if (type.equals("part")) {
            meta.displayName(Component.text("Part of the Coin", NamedTextColor.GOLD));
            meta.lore(java.util.List.of(Component.text("A piece of the OREO currency", NamedTextColor.GRAY)));
            meta.setItemModel(NamespacedKey.fromString("oreo_coin:part_of_coin"));
        } else {
            meta.displayName(Component.text("OREO Coin", NamedTextColor.YELLOW));
            meta.lore(java.util.List.of(Component.text("The main OREO currency", NamedTextColor.GRAY)));
            meta.setItemModel(NamespacedKey.fromString("oreo_coin:oreo_coin"));
        }

        meta.getPersistentDataContainer().set(coinTypeKey, PersistentDataType.STRING, type);
        item.setItemMeta(meta);
        return item;
    }

    private boolean isCoin(ItemStack item, String type) {
        if (item == null || item.getType() != Material.PAPER || !item.hasItemMeta()) return false;
        String stored = item.getItemMeta().getPersistentDataContainer()
                .get(coinTypeKey, PersistentDataType.STRING);
        return type.equals(stored);
    }

    @Override
    public void onDisable() {
        Bukkit.removeRecipe(partRecipeKey);
        Bukkit.removeRecipe(oreoRecipeKey);
    }

    @Override
    public List<String> onTabComplete(CommandSender sender, Command command, String alias, String[] args) {
        List<String> out = new ArrayList<>();
        if (!sender.hasPermission("oreocoin.admin")) return out;
        String cur = args[args.length - 1].toLowerCase();
        List<String> options = switch (args.length) {
            case 1 -> List.of("give", "take");
            case 2 -> Bukkit.getOnlinePlayers().stream().map(Player::getName).toList();
            case 3 -> List.of("part", "oreo");
            case 4 -> List.of("1", "10", "64");
            default -> List.of();
        };
        for (String o : options) if (o.toLowerCase().startsWith(cur)) out.add(o);
        return out;
    }

    private void registerRecipes() {
        Bukkit.removeRecipe(partRecipeKey);
        Bukkit.removeRecipe(oreoRecipeKey);
        ShapedRecipe part = new ShapedRecipe(partRecipeKey, createCoin("part", 1));
        part.shape("CCC", "CDC", "CCC");
        part.setIngredient('C', Material.COPPER_INGOT);
        part.setIngredient('D', Material.DIAMOND);
        Bukkit.addRecipe(part);

        ShapedRecipe oreo = new ShapedRecipe(oreoRecipeKey, createCoin("oreo", 1));
        oreo.shape("GGG", "GPG", "GGG");
        oreo.setIngredient('G', Material.GOLD_INGOT);
        oreo.setIngredient('P', new RecipeChoice.ExactChoice(createCoin("part", 1)));
        Bukkit.addRecipe(oreo);
    }

    @Override
    public boolean onCommand(CommandSender sender, Command command, String label, String[] args) {
        if (!command.getName().equalsIgnoreCase("coins")) return false;

        if (!sender.hasPermission("oreocoin.admin")) {
            sender.sendMessage(Component.text("You don't have permission.", NamedTextColor.RED));
            return true;
        }

        if (args.length != 4 || !(args[0].equalsIgnoreCase("give") || args[0].equalsIgnoreCase("take"))) {
            sender.sendMessage(Component.text(
                    "Usage: /coins give|take <player> <part|oreo> <amount>", NamedTextColor.YELLOW));
            return true;
        }

        Player target = Bukkit.getPlayerExact(args[1]);
        if (target == null) {
            sender.sendMessage(Component.text("Player is not online.", NamedTextColor.RED));
            return true;
        }

        String type = args[2].equalsIgnoreCase("part") ? "part"
                : args[2].equalsIgnoreCase("oreo") || args[2].equalsIgnoreCase("oreo") ? "oreo" : null;
        if (type == null) {
            sender.sendMessage(Component.text("Coin must be part or oreo.", NamedTextColor.RED));
            return true;
        }

        int amount;
        try {
            amount = Integer.parseInt(args[3]);
            if (amount < 1 || amount > 6400) throw new NumberFormatException();
        } catch (NumberFormatException ex) {
            sender.sendMessage(Component.text("Amount must be between 1 and 6400.", NamedTextColor.RED));
            return true;
        }

        if (args[0].equalsIgnoreCase("give")) {
            Map<Integer, ItemStack> leftover = target.getInventory().addItem(createCoin(type, amount));
            leftover.values().forEach(item -> target.getWorld().dropItemNaturally(target.getLocation(), item));
            sender.sendMessage(Component.text("Gave " + amount + " " + type + " coin(s) to " + target.getName() + ".", NamedTextColor.GREEN));
            target.sendMessage(Component.text("You received " + amount + " coin(s).", NamedTextColor.GREEN));
            return true;
        }

        int found = 0;
        for (ItemStack item : target.getInventory().getContents()) {
            if (isCoin(item, type)) found += item.getAmount();
        }
        if (found < amount) {
            sender.sendMessage(Component.text("Player only has " + found + " of this coin.", NamedTextColor.RED));
            return true;
        }

        int remaining = amount;
        ItemStack[] contents = target.getInventory().getContents();
        for (int i = 0; i < contents.length && remaining > 0; i++) {
            ItemStack item = contents[i];
            if (!isCoin(item, type)) continue;
            int remove = Math.min(remaining, item.getAmount());
            item.setAmount(item.getAmount() - remove);
            remaining -= remove;
            if (item.getAmount() <= 0) contents[i] = null;
        }
        target.getInventory().setContents(contents);
        sender.sendMessage(Component.text("Removed " + amount + " coin(s) from " + target.getName() + ".", NamedTextColor.GREEN));
        target.sendMessage(Component.text(amount + " coin(s) were removed from your inventory.", NamedTextColor.RED));
        return true;
    }
}
