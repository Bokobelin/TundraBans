package org.eraz.tundraBans;

import org.bukkit.event.EventHandler;
import org.bukkit.event.Listener;
import org.bukkit.event.player.PlayerJoinEvent;
import org.bukkit.entity.Player;
import org.bukkit.configuration.file.FileConfiguration;

import java.time.format.DateTimeFormatter;

public class BanListener implements Listener {
    private final FileConfiguration config;

    public BanListener(FileConfiguration config) {
        this.config = config;
    }

    @EventHandler
    public void onPlayerJoin(PlayerJoinEvent event) {
        Player p = event.getPlayer();
        String name = p.getName();
        if (PunishmentsHistory.isBanned(name)) {
            String reason = PunishmentsHistory.getBanReason(name);
            String until = "";
            if (PunishmentsHistory.getTempbanUntil(name) != null) {
                until = "\nUnban: " + PunishmentsHistory.getTempbanUntil(name)
                        .format(DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm"));
            }
            String msg = config.getString("ban-message", "&cYou are banned!\nReason: {reason}{until}")
                    .replace("{reason}", reason == null ? "No reason" : reason)
                    .replace("{until}", until)
                    .replace("&", "§");
            p.kickPlayer(msg);
        } else if (PunishmentsHistory.getWarns(name) > 0) {
            String warnMsg = config.getString("warn-message", "&eYou have {warns} warning(s): {reason}")
                    .replace("{warns}", String.valueOf(PunishmentsHistory.getWarns(name)))
                    .replace("{reason}", PunishmentsHistory.getLastWarnReason(name) == null ? "" : PunishmentsHistory.getLastWarnReason(name))
                    .replace("&", "§");
            p.sendMessage(warnMsg);
        }
    }
}