package dev.piplabs;

import com.github.puregero.multilib.MultiLib;
import dev.piplabs.storage.DatabaseHandler;
import dev.piplabs.storage.StorageHandler;
import org.bukkit.Color;
import org.bukkit.plugin.java.JavaPlugin;
import org.postgresql.Driver;

import java.sql.DriverManager;
import java.sql.SQLException;
import java.util.HashMap;
import java.util.logging.Logger;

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
    public static HashMap<String, Integer> counter = new HashMap<>();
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

        if(getConfig().getBoolean("use_multipaper")) {
            try {
                DriverManager.registerDriver(new Driver());
                storageHandler = new DatabaseHandler(getLogger(),
                        getConfig().getString("database.url"),
                        getConfig().getString("database.username"),
                        getConfig().getString("database.password"));
            } catch (SQLException e) {
                getLogger().info(getConfig().getString("database.url"));
                getLogger().severe("SQL Exception in initialising database: Error code" + e.getErrorCode());
                getLogger().severe(e.getMessage());
                getLogger().severe("SQL State: " + e.getSQLState());
                getLogger().severe("Disabling the plugin.");
                setEnabled(false);
            }
        } else {
            storageHandler = null; //TODO implement a local storage handler
        }

        getServer().getPluginManager().registerEvents(new EventListener(storageHandler), this);

        this.getCommand("multipaper").setExecutor(new CommandExample(this));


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
}
