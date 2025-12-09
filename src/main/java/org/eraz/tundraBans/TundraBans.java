package org.eraz.tundraBans;

import dev.jorel.commandapi.CommandAPICommand;
import dev.jorel.commandapi.arguments.StringArgument;
import dev.jorel.commandapi.executors.CommandExecutor;
import net.kyori.adventure.text.Component;
import org.bukkit.Bukkit;
import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.Listener;
import org.bukkit.event.server.ServerLoadEvent;
import org.bukkit.plugin.java.JavaPlugin;

import java.util.Arrays;
import java.util.List;

public final class TundraBans extends JavaPlugin {

    @Override
    public void onEnable() {
        saveDefaultConfig();
        PunishmentsHistory.init(getDataFolder());
        getServer().getPluginManager().registerEvents(new BanListener(getConfig()), this);
        getServer().getPluginManager().registerEvents(new Listener() {
            @EventHandler
            public void onServerLoad(ServerLoadEvent event) {
                registerCommands();
            }
        }, this);
    }

    private void registerCommands() {
        new CommandAPICommand("tundrabans")
                .withAliases("tb", "tbans")
                .executes((CommandExecutor) (sender, args) -> sender.sendMessage("TundraBans v1.0 by Bokobelin"))
                .register();

        new CommandAPICommand("history")
                .withAliases("h", "hist")
                .withArguments(new StringArgument("player"))
                .executes((sender, args) -> {
                    String player = (String) args.get(0);
                    sender.sendMessage(PunishmentsHistory.getFormattedHistory(player));
                })
                .register();

        new CommandAPICommand("unban")
                .withArguments(new StringArgument("player"))
                .executes((sender, args) -> {
                    String player = (String) args.get(0);
                    PunishmentsHistory.unban(player);
                    sender.sendMessage("Player " + player + " has been unbanned.");
                })
                .register();

        new CommandAPICommand("ban")
                .withArguments(new StringArgument("player"), new StringArgument("reason"))
                .executes((sender, args) -> {
                    String player = (String) args.get(0);
                    String reason = (String) args.get(1);
                    PunishmentsHistory.ban(player, reason);
                    sender.sendMessage("Player " + player + " has been banned. Reason: " + reason);

                    Player online = Bukkit.getPlayerExact(player);
                    if (online != null) {
                        String msg = getConfig().getString("ban-message", "&cYou are banned!\nReason: {reason}")
                                .replace("{reason}", reason == null ? "No reason" : reason)
                                .replace("&", "§");
                        online.kick(Component.text(msg));
                    }
                })
                .register();

        new CommandAPICommand("tempban")
                .withAliases("tban")
                .withArguments(new StringArgument("player"), new StringArgument("duration"), new StringArgument("reason"))
                .executes((sender, args) -> {
                    String player = (String) args.get(0);
                    String duration = (String) args.get(1);
                    String reason = (String) args.get(2);
                    PunishmentsHistory.tempban(player, duration, reason);
                    sender.sendMessage("Player " + player + " has been tempbanned for " + duration + ". Reason: " + reason);

                    Player online = Bukkit.getPlayerExact(player);
                    if (online != null) {
                        String until = "";
                        if (PunishmentsHistory.getTempbanUntil(player) != null) {
                            until = "\nUnban: " + PunishmentsHistory.getTempbanUntil(player).format(java.time.format.DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm"));
                        }
                        String msg = getConfig().getString("ban-message", "&cYou are banned!\nReason: {reason}{until}")
                                .replace("{reason}", reason == null ? "No reason" : reason)
                                .replace("{until}", until)
                                .replace("&", "§");
                        online.kick(Component.text(msg));
                    }
                })
                .register();

        new CommandAPICommand("warn")
                .withArguments(new StringArgument("player"), new StringArgument("reason"))
                .executes((sender, args) -> {
                    String player = (String) args.get(0);
                    String reason = (String) args.get(1);
                    PunishmentsHistory.warn(player, reason);
                    sender.sendMessage("Player " + player + " has been warned. Reason: " + reason);

                    Player online = Bukkit.getPlayerExact(player);
                    if (online != null) {
                        String warnMsg = getConfig().getString("warn-message", "&eYou have {warns} warning(s): {reason}")
                                .replace("{warns}", String.valueOf(PunishmentsHistory.getWarns(player)))
                                .replace("{reason}", reason == null ? "" : reason)
                                .replace("&", "§");
                        online.sendMessage(warnMsg);
                    }
                })
                .register();

        new CommandAPICommand("unwarn")
                .withArguments(new StringArgument("player"))
                .executes((sender, args) -> {
                    String player = (String) args.get(0);
                    PunishmentsHistory.unwarn(player);
                    sender.sendMessage("Player " + player + " has been unwarned.");
                })
                .register();
    }

    @Override
    public void onDisable() {
        // Plugin shutdown logic
    }
}