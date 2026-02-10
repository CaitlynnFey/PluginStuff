package dev.piplabs;

import dev.piplabs.storage.StorageHandler;
import org.bukkit.event.EventHandler;
import org.bukkit.event.Listener;
import org.bukkit.event.player.PlayerJoinEvent;
import org.bukkit.event.player.PlayerQuitEvent;

//The two hardest things in computer science are concurrency, naming things, and off-by-one errors.
//I am only handling two of those here.
public class EventListener implements Listener {
    StorageHandler storage;

    public EventListener(StorageHandler storage) {
        this.storage = storage;
    }

    // Multipaper guarantees this will only be called on the local server
    @EventHandler
    public void onPlayerJoin(PlayerJoinEvent e) {
        String uuid = e.getPlayer().getUniqueId().toString();
        PluginBase.counter.put(uuid, storage.getOrCreate(uuid));
    }

    // Multipaper guarantees this will only be called on the local server
    // we flush on leave to make sure the size of the hashmap doesn't go ballistic
    @EventHandler
    public void onPlayerLeave(PlayerQuitEvent e) {
        String uuid = e.getPlayer().getUniqueId().toString();
        storage.flushAndPop(uuid);
    }
}
