package dev.azamplug.mutualgreetings;

import org.bukkit.Bukkit;
import org.bukkit.ChatColor;
import org.bukkit.Location;
import org.bukkit.command.PluginCommand;
import org.bukkit.plugin.java.JavaPlugin;

import java.time.Duration;
import java.time.Instant;
import java.util.HashSet;
import java.util.Set;
import java.util.UUID;

public final class MutualGreetingsPlugin extends JavaPlugin {
    private RequestRegistry requests;
    private final Set<UUID> incomingOptedIn = new HashSet<>();
    private final Set<UUID> incomingOptedOut = new HashSet<>();
    private double maxDistance;
    private long timeoutSeconds;

    @Override
    public void onEnable() {
        saveDefaultConfig();
        maxDistance = getConfig().getDouble("max-distance-blocks");
        timeoutSeconds = getConfig().getLong("request-timeout-seconds");
        if (!Double.isFinite(maxDistance) || maxDistance <= 0 || timeoutSeconds <= 0) {
            throw new IllegalStateException("max-distance-blocks and request-timeout-seconds must be positive");
        }
        requests = new RequestRegistry(Duration.ofSeconds(timeoutSeconds));

        PluginCommand command = getCommand("social");
        if (command == null) {
            throw new IllegalStateException("The /social command is missing from plugin.yml");
        }
        SocialCommand socialCommand = new SocialCommand(this);
        command.setExecutor(socialCommand);
        command.setTabCompleter(socialCommand);
        Bukkit.getPluginManager().registerEvents(new PlayerLifecycleListener(this), this);
        Bukkit.getScheduler().runTaskTimer(this, this::expireRequests, 20L, 20L);
    }

    boolean isIncomingEnabled(UUID playerId) {
        return getConfig().getBoolean("incoming-enabled-by-default", true)
                ? !incomingOptedOut.contains(playerId)
                : incomingOptedIn.contains(playerId);
    }

    void setIncomingEnabled(UUID playerId, boolean enabled) {
        if (enabled) {
            incomingOptedOut.remove(playerId);
            incomingOptedIn.add(playerId);
            return;
        }
        incomingOptedIn.remove(playerId);
        incomingOptedOut.add(playerId);
        requests.findFor(playerId, now())
                .filter(request -> request.targetId().equals(playerId))
                .flatMap(request -> requests.cancelFor(playerId))
                .ifPresent(request -> notifySender(request.senderId()));
    }

    RequestRegistry requests() {
        return requests;
    }

    Instant now() {
        return Instant.now();
    }

    double maxDistance() {
        return maxDistance;
    }

    long timeoutSeconds() {
        return timeoutSeconds;
    }

    String message(String key, String... replacements) {
        String text = getConfig().getString("messages." + key);
        if (text == null) {
            throw new IllegalStateException("Missing configured message: " + key);
        }
        for (int i = 0; i + 1 < replacements.length; i += 2) {
            text = text.replace(replacements[i], replacements[i + 1]);
        }
        return ChatColor.translateAlternateColorCodes('&', text);
    }

    void send(org.bukkit.command.CommandSender recipient, String key, String... replacements) {
        recipient.sendMessage(message(key, replacements));
    }

    boolean areWithinRange(Location first, Location second) {
        return first.getWorld() != null
                && first.getWorld().equals(second.getWorld())
                && first.distanceSquared(second) <= maxDistance * maxDistance;
    }

    private void expireRequests() {
        for (PendingRequest request : requests.expire(now())) {
            var sender = Bukkit.getPlayer(request.senderId());
            var target = Bukkit.getPlayer(request.targetId());
            if (sender != null) {
                send(sender, "request-expired");
            }
            if (target != null) {
                send(target, "request-expired");
            }
        }
    }

    void handleQuit(UUID playerId) {
        incomingOptedIn.remove(playerId);
        incomingOptedOut.remove(playerId);
        requests.cancelFor(playerId).ifPresent(request -> {
            UUID otherId = request.senderId().equals(playerId) ? request.targetId() : request.senderId();
            notifySender(otherId);
        });
    }

    private void notifySender(UUID playerId) {
        var sender = Bukkit.getPlayer(playerId);
        if (sender != null) {
            send(sender, "request-cancelled");
        }
    }
}
