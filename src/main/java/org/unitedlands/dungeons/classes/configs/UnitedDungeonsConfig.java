package org.unitedlands.dungeons.classes.configs;

import org.bukkit.Particle;
import org.unitedlands.annotations.UnitedConfig;
import org.unitedlands.annotations.UnitedSection;
import org.unitedlands.annotations.UnitedSetting;
import org.unitedlands.registrars.config.UnitedConfigHandler;
import org.unitedlands.registrars.config.UnitedConfigs;

@UnitedConfig(file = "config.yml")
public interface UnitedDungeonsConfig extends UnitedConfigHandler {

    static UnitedDungeonsConfig get() { return UnitedConfigs.get(UnitedDungeonsConfig.class); }

    @UnitedSection(key = "general")
    GeneralSettings general();

    record GeneralSettings(
        @UnitedSetting(key = "tick-frequency",         def = "1")                  long   tickFrequency,
        @UnitedSetting(key = "player-lock-cooldown",   def = "120")                int    playerLockCooldown,
        @UnitedSetting(key = "auto-reset-time",        def = "1800")               long   autoResetTime,
        @UnitedSetting(key = "max-barrier-height",     def = "8")                  int    maxBarrierHeight,
        @UnitedSetting(key = "boss-music",             def = "sound.battle_music") String bossMusic,
        @UnitedSetting(key = "boss-music-loop-length", def = "480")                long   bossMusicLoopLength
    ) { }

    @UnitedSection(key = "visualisation")
    VisualisationSettings visualisation();

    record VisualisationSettings(
        @UnitedSetting(key = "dungeon-center.particle", def = "SOUL_FIRE_FLAME")     Particle dungeonCenterParticle,
        @UnitedSetting(key = "room-edge.particle",      def = "FLAME")               Particle roomEdgeParticle,
        @UnitedSetting(key = "room-edge.density",       def = "2")                   double   roomEdgeDensity,
        @UnitedSetting(key = "spawner.particle",        def = "RAID_OMEN")           Particle spawnerParticle,
        @UnitedSetting(key = "loot-chest.particle",     def = "HAPPY_VILLAGER")      Particle lootChestParticle,
        @UnitedSetting(key = "lock-chest.particle",     def = "ANGRY_VILLAGER")      Particle lockChestParticle,
        @UnitedSetting(key = "supply-chest.particle",   def = "SOUL")                Particle supplyChestParticle,
        @UnitedSetting(key = "barrier.particle",        def = "CAMPFIRE_COSY_SMOKE") Particle barrierParticle,
        @UnitedSetting(key = "warp.particle",           def = "WITCH")               Particle warpParticle
    ) { }

    @UnitedSection(key = "town-screen")
    TownScreenSettings townScreen();

    record TownScreenSettings(
        @UnitedSetting(key = "enabled", def = "true") boolean enabled
    ) { }

    @UnitedSection(key = "map")
    MapSettings map();

    record MapSettings(
        @UnitedSetting(key = "enabled",            def = "true")                      boolean enabled,
        @UnitedSetting(key = "time-format",        def = "dd MMM HH:mm z")            String  timeFormat,
        @UnitedSetting(key = "fill-color",         def = "#ff694033")                 String  fillColor,
        @UnitedSetting(key = "stroke-color",       def = "#ff6940")                   String  strokeColor,
        @UnitedSetting(key = "status.open",        def = "Open")                      String  statusOpen,
        @UnitedSetting(key = "status.closed",      def = "Closed")                    String  statusClosed,
        @UnitedSetting(key = "status.locked",      def = "Locked (until {end})")      String  statusLocked,
        @UnitedSetting(key = "status.on-cooldown", def = "On Cooldown (until {end})") String  statusOnCooldown,
        @UnitedSetting(key = "info-box",           def = "{dungeon-name}")            String  infoBox
    ) { }

}
