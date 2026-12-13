package org.unitedlands.dungeons.listeners;

import org.bukkit.event.EventHandler;
import org.bukkit.event.Listener;
import org.bukkit.event.player.PlayerQuitEvent;
import org.bukkit.event.server.ServerLoadEvent;
import org.unitedlands.annotations.UnitedListener;
import org.unitedlands.dungeons.managers.DungeonManager;
import org.unitedlands.dungeons.managers.EffectsManager;
import org.unitedlands.dungeons.managers.DungeonController;
import org.unitedlands.utils.United;

@UnitedListener
public class ServerListener implements Listener {


    @EventHandler
    public void onServerLoad(ServerLoadEvent event) {
        DungeonManager.instance().loadDungeons();
        DungeonController.instance().startChecks();
        United.logger().info("UnitedDungeons initialized.");
    }


    @EventHandler
    public void onPlayerQuit(PlayerQuitEvent event) {
        EffectsManager.instance().removeViewer(event.getPlayer());
        EffectsManager.instance().stopBossMusicForPlayer(event.getPlayer());
    }
}
