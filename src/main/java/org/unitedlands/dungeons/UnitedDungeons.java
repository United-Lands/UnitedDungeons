package org.unitedlands.dungeons;

import org.bukkit.Bukkit;
import org.bukkit.plugin.Plugin;
import org.bukkit.plugin.java.JavaPlugin;
import org.unitedlands.dungeons.managers.DungeonManager;
import org.unitedlands.dungeons.managers.EffectsManager;
import org.unitedlands.dungeons.managers.LootChestManager;
import org.unitedlands.dungeons.managers.MobManager;
import org.unitedlands.utils.United;

public class UnitedDungeons extends JavaPlugin {

    private static UnitedDungeons instance;

    // private MapTownyIntegration mapTownyIntegration;

    @Override
    public void onEnable() {

        instance = this;

        United.logger().info("****************************");
        United.logger().info("    | |__  o _|_ _  _|      ");
        United.logger().info("    |_|| | |  |_(/_(_|      ");
        United.logger().info("     _        _             ");
        United.logger().info("    | \\   __ (_| _  _ __  _ ");
        United.logger().info("    |_/|_|| |__|(/_(_)| |_> ");
        United.logger().info("****************************");

        saveDefaultConfig();

        try {
            createManagers();
        } catch (Exception ex) {
            United.logger().error("UnitedDungeons failed to start and will be disabled: " + ex.getMessage());
            getServer().getPluginManager().disablePlugin(this);
            return;
        }

        loadIntegrations();

    }

    private void createManagers() {
        new DungeonManager();
        new LootChestManager();
        new MobManager();
        new EffectsManager();
    }

    private void loadIntegrations() {
        Plugin ul = Bukkit.getPluginManager().getPlugin("UnitedLands");
        if (ul != null && ul.isEnabled())
            United.logger().info("UnitedLands found, enabling integration.");
        // Plugin mapTowny = Bukkit.getPluginManager().getPlugin("MapTowny");
        // if (mapTowny != null && mapTowny.isEnabled()) {
        // United.logger().info("MapTowny found, enabling integration.");
        // mapTownyIntegration = new MapTownyIntegration(this);
        // }
    }

    @Override
    public void onDisable() {
        runShutdownStep("effects", () -> {
            if (EffectsManager.instance() != null)
                EffectsManager.instance().shutdown();
        });
        runShutdownStep("dungeon checks", () -> {
            if (DungeonManager.instance() != null)
                DungeonManager.instance().stopChecks();
        });
        runShutdownStep("dungeon data", () -> {
            if (DungeonManager.instance() != null)
                DungeonManager.instance().saveAllDungeons();
        });
    }

    private void runShutdownStep(String name, Runnable step) {
        try {
            step.run();
        } catch (Exception ex) {
            United.logger().error("Error while shutting down " + name + ": " + ex.getMessage());
        }
    }

    public static UnitedDungeons instance() {
        return instance;
    }

}
