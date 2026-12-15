package dev.azamplug.mutualgreetings;

import org.bukkit.event.EventHandler;
import org.bukkit.event.Listener;
import org.bukkit.event.player.PlayerQuitEvent;

final class PlayerLifecycleListener implements Listener {
    private final MutualGreetingsPlugin plugin;

    PlayerLifecycleListener(MutualGreetingsPlugin plugin) {
        this.plugin = plugin;
    }

    @EventHandler
    public void onPlayerQuit(PlayerQuitEvent event) {
        plugin.handleQuit(event.getPlayer().getUniqueId());
    }
}
