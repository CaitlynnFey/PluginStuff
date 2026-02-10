package dev.piplabs;

import com.github.puregero.multilib.MultiLib;
import org.bukkit.Bukkit;
import org.bukkit.Material;
import org.bukkit.command.Command;
import org.bukkit.command.CommandExecutor;
import org.bukkit.command.CommandSender;
import org.bukkit.entity.Player;
import org.bukkit.inventory.ItemStack;

import java.util.UUID;

public class CommandExample implements CommandExecutor {

    public CommandExample(PluginBase parent) {
        MultiLib.onString(parent, "pluginbase:commands", (data) -> {
            //we can assume it's a player

            handleMultipaperTest(Bukkit.getPlayer(UUID.fromString(data)));
        });
    }

    @Override
    public boolean onCommand(CommandSender source, Command c, String label, String[] args) {
        source.sendMessage("ok " + MultiLib.getLocalServerName());
        if(source instanceof Player p) {
            return handleMultipaperTest(p);
        }

        return false;
    }

    public boolean handleMultipaperTest(Player p) {
        if(MultiLib.isExternalPlayer(p)) {
            MultiLib.notifyOwningServer(p, "pluginbase:command", p.getUniqueId().toString());
            return true;
        }
        ItemStack paper = new ItemStack(Material.PAPER);
        paper.setAmount(PluginBase.counter.get(p.getUniqueId().toString()));
        PluginBase.counter.put(p.getUniqueId().toString(), PluginBase.counter.get(p.getUniqueId().toString()) + 1);
        p.getInventory().addItem(paper);
        return true;
    }
}
