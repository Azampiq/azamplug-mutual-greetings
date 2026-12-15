package dev.azamplug.mutualgreetings;

import org.bukkit.Bukkit;
import org.bukkit.command.Command;
import org.bukkit.command.CommandExecutor;
import org.bukkit.command.CommandSender;
import org.bukkit.command.TabCompleter;
import org.bukkit.entity.Player;

import java.util.List;
import java.util.Locale;
import java.util.UUID;

final class SocialCommand implements CommandExecutor, TabCompleter {
    private final MutualGreetingsPlugin plugin;

    SocialCommand(MutualGreetingsPlugin plugin) {
        this.plugin = plugin;
    }

    @Override
    public boolean onCommand(CommandSender sender, Command command, String label, String[] args) {
        if (!(sender instanceof Player player)) {
            plugin.send(sender, "players-only");
            return true;
        }
        if (!player.hasPermission("azamplug.social.use")) {
            plugin.send(player, "permission-denied");
            return true;
        }
        if (args.length != 1) {
            plugin.send(player, "usage");
            return true;
        }

        switch (args[0].toLowerCase(Locale.ROOT)) {
            case "on" -> setIncoming(player, true);
            case "off" -> setIncoming(player, false);
            case "accept" -> resolve(player, true);
            case "deny" -> resolve(player, false);
            default -> sendRequest(player, args[0]);
        }
        return true;
    }

    private void setIncoming(Player player, boolean enabled) {
        plugin.setIncomingEnabled(player.getUniqueId(), enabled);
        plugin.send(player, enabled ? "incoming-enabled" : "incoming-disabled");
    }

    private void sendRequest(Player sender, String targetName) {
        Player target = Bukkit.getPlayerExact(targetName);
        if (target == null) {
            plugin.send(sender, "player-not-found");
            return;
        }
        if (sender.getUniqueId().equals(target.getUniqueId())) {
            plugin.send(sender, "self-request");
            return;
        }
        if (!plugin.isIncomingEnabled(target.getUniqueId())) {
            plugin.send(sender, "incoming-disabled-target");
            return;
        }
        if (!sender.getWorld().equals(target.getWorld())) {
            plugin.send(sender, "different-world");
            return;
        }
        if (!plugin.areWithinRange(sender.getLocation(), target.getLocation())) {
            plugin.send(sender, "too-far", "{distance}", formatDistance(plugin.maxDistance()));
            return;
        }

        RequestRegistry.CreateStatus status = plugin.requests().create(
                sender.getUniqueId(), target.getUniqueId(), plugin.now());
        if (status == RequestRegistry.CreateStatus.PARTICIPANT_BUSY) {
            plugin.send(sender, "request-busy");
            return;
        }
        plugin.send(sender, "request-sent", "{player}", target.getName());
        plugin.send(target, "request-received", "{player}", sender.getName());
    }

    private void resolve(Player recipient, boolean accept) {
        RequestRegistry.Decision decision = accept
                ? plugin.requests().accept(recipient.getUniqueId(), plugin.now())
                : plugin.requests().deny(recipient.getUniqueId(), plugin.now());
        switch (decision.status()) {
            case NO_PENDING_REQUEST -> plugin.send(recipient, "request-missing");
            case NOT_RECIPIENT -> plugin.send(recipient, "request-not-recipient");
            case DENIED -> {
                Player sender = Bukkit.getPlayer(decision.request().senderId());
                plugin.send(recipient, "request-denied-recipient");
                if (sender != null) {
                    plugin.send(sender, "request-denied-sender", "{player}", recipient.getName());
                }
            }
            case ACCEPTED -> greet(recipient, decision.request());
        }
    }

    private void greet(Player recipient, PendingRequest request) {
        Player sender = Bukkit.getPlayer(request.senderId());
        if (sender == null) {
            plugin.send(recipient, "request-cancelled");
            return;
        }
        if (!sender.getWorld().equals(recipient.getWorld())) {
            plugin.send(recipient, "different-world");
            plugin.send(sender, "request-cancelled");
            return;
        }
        if (!plugin.areWithinRange(sender.getLocation(), recipient.getLocation())) {
            plugin.send(recipient, "too-far", "{distance}", formatDistance(plugin.maxDistance()));
            plugin.send(sender, "request-cancelled");
            return;
        }
        plugin.send(recipient, "request-accepted-recipient", "{player}", sender.getName());
        plugin.send(sender, "request-accepted-sender", "{player}", recipient.getName());
    }

    private String formatDistance(double distance) {
        return distance == Math.rint(distance) ? Long.toString((long) distance) : Double.toString(distance);
    }

    @Override
    public List<String> onTabComplete(CommandSender sender, Command command, String alias, String[] args) {
        if (!(sender instanceof Player player) || args.length != 1) {
            return List.of();
        }
        String prefix = args[0].toLowerCase(Locale.ROOT);
        List<String> options = Bukkit.getOnlinePlayers().stream()
                .filter(target -> !target.getUniqueId().equals(player.getUniqueId()))
                .filter(target -> target.getWorld().equals(player.getWorld()))
                .filter(target -> plugin.areWithinRange(player.getLocation(), target.getLocation()))
                .map(Player::getName)
                .filter(name -> name.toLowerCase(Locale.ROOT).startsWith(prefix))
                .toList();
        return List.of("accept", "deny", "on", "off").stream()
                .filter(option -> option.startsWith(prefix))
                .collect(java.util.stream.Collectors.collectingAndThen(
                        java.util.stream.Collectors.toList(),
                        commands -> {
                            commands.addAll(options);
                            return commands;
                        }));
    }
}
