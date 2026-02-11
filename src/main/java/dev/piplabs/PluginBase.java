package dev.piplabs;

import com.github.puregero.multilib.MultiLib;
import dev.piplabs.storage.DatabaseHandler;
import dev.piplabs.storage.FileHandler;
import dev.piplabs.storage.StorageHandler;
import org.bukkit.Bukkit;
import org.bukkit.Color;
import org.bukkit.plugin.java.JavaPlugin;

import java.util.HashMap;
import java.util.Objects;

public class PluginBase extends JavaPlugin  {
    // Example data storage with a notification based MultiLib storage
    // This storage should not be used to store critical information as it is
    // volatile in the event of a crash. It is flushed with shutdowns and
    // such, and can be configured to be flushed relatively frequently but is
    // still susceptible to data loss. If this was critical data, the data
    // should be written to the database on every change if possible.
    // Using this for local storage should greatly improve performance over
    // querying a database. This works because each server should only ever
    // store data it owns.
    public static final HashMap<String, Integer> counter = new HashMap<>();
    // In theory, you could use get/setPersistentData from MultiLib for this,
    // but this example does not need synchronisation across servers and
    // changes are completed via notifications. This should be ideal for
    // this application. Consideration is to be taken if one is to use this
    // example in other contexts.

    StorageHandler storageHandler = null;

    @Override
    public void onEnable() {
        saveDefaultConfig();
        getLogger().info(Color.GREEN + "Server: " + MultiLib.getLocalServerName());

        if(getConfig().getBoolean("use_external")) {
            storageHandler = new DatabaseHandler(this,
                    getConfig().getString("database.url"),
                    getConfig().getString("database.username"),
                    getConfig().getString("database.password"));
            if(!((DatabaseHandler) storageHandler).isValid())
                storageHandler = null; // fallback to local storage

        }
        if(storageHandler == null) { // if not previously set or unset -> if not external or error in db
            storageHandler = new FileHandler(this);
        }

        getServer().getPluginManager().registerEvents(new EventListener(storageHandler), this);

        Objects.requireNonNull(this.getCommand("multipaper")).setExecutor(new CommandExample(this));


    }

    @Override
    public void onDisable() {
        if (storageHandler==null) { // yes, i can just do if(db). I think it is less readable in this context
            return;
        }
        storageHandler.flushAll();
        storageHandler.cleanup();
        getLogger().info("Disable Plugin: PluginBase");
    }

    public void failGracefully() {
        Bukkit.broadcastMessage(Color.RED + "Disabling PluginBase due to an error.");
        getLogger().info("If you suspect this to be a bug, please contact the developer.");
        getLogger().info("Please check storage space and permissions before reporting a bug.");
        setEnabled(false);
    }
}
