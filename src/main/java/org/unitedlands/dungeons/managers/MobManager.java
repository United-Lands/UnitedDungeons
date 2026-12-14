package org.unitedlands.dungeons.managers;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Set;
import java.util.UUID;

import org.bukkit.Bukkit;
import org.unitedlands.UnitedLib;
import org.unitedlands.dungeons.classes.Dungeon;
import org.unitedlands.dungeons.classes.Spawner;
import org.unitedlands.utils.United;

public class MobManager {

    private static MobManager instance;

    public static MobManager instance() {
        return instance;
    }

    private HashMap<UUID, Spawner> mobList = new HashMap<>();
    private HashMap<Spawner, Set<UUID>> spawnerMobs = new HashMap<>();

    public MobManager() {
        instance = this;
    }

    public void createMob(Dungeon dungeon, Spawner spawner) {

        double level = 1;
        if (dungeon.scaleMobLevels())
        {
            if (dungeon.getSession().isLocked() && dungeon.getSession().getLockedPlayers().size() > 1)
                level = dungeon.getSession().getLockedPlayers().size();
            else if (dungeon.getSession().getPlayersInDungeon().size() > 1)
                level = dungeon.getSession().getPlayersInDungeon().size();
        }

        var newMobUuid = UnitedLib.getInstance().getMobFactory().createMobAtLocation(spawner.getMobType(), spawner.getLocation(), level);
        if (newMobUuid == null) {
            United.logger().error("Error creating new mob for spawner " + spawner.getUuid());
            return;
        }
        var entity = Bukkit.getEntity(newMobUuid);
        if (entity != null)
            entity.setPersistent(false);

        registerMob(newMobUuid, spawner);
    }

    // Remove mobs that have been unloaded for external reasons (e.g. chunk unloads,
    // kill commands)
    public void pruneMobs() {
        List<UUID> mobsToPrune = new ArrayList<>();
        for (var mobId : mobList.keySet()) {
            var entity = Bukkit.getEntity(mobId);
            if (entity == null)
                mobsToPrune.add(mobId);
        }
        for (var mobId : mobsToPrune)
            deregisterMob(mobId);
    }

    public void removeAllSpawnerMobs(Spawner spawner) {
        var uuids = getSpawnerMobUUIDs(spawner);
        if (uuids == null || uuids.isEmpty())
            return;

        for (var uuid : uuids) {
            var entity = Bukkit.getEntity(uuid);
            if (entity != null)
                entity.remove();

            deregisterMob(uuid);
        }
    }

    public void checkMobKill(UUID uuid) {
        if (isMobRegistered(uuid)) {
            Spawner spawner = mobList.get(uuid);
            deregisterMob(uuid);
            spawner.registerKill();
            spawner.checkCompletion();
        }
    }

    public List<UUID> getSpawnerMobUUIDs(Spawner spawner) {
        var mobs = spawnerMobs.get(spawner);
        if (mobs == null)
            return new ArrayList<>();
        return new ArrayList<>(mobs);
    }

    public long getMobCount(Spawner spawner) {
        var mobs = spawnerMobs.get(spawner);
        return mobs == null ? 0 : mobs.size();
    }

    public void registerMob(UUID uuid, Spawner spawner) {
        if (mobList.containsKey(uuid))
            return;
        mobList.put(uuid, spawner);
        spawnerMobs.computeIfAbsent(spawner, s -> new HashSet<>()).add(uuid);
    }

    public void deregisterMob(UUID uuid) {
        var spawner = mobList.remove(uuid);
        if (spawner == null)
            return;
        var mobs = spawnerMobs.get(spawner);
        if (mobs == null)
            return;
        mobs.remove(uuid);
        if (mobs.isEmpty())
            spawnerMobs.remove(spawner);
    }

    public boolean isMobRegistered(UUID uuid) {
        return mobList.containsKey(uuid);
    }

    public List<UUID> getMobUUIDs() {
        return new ArrayList<UUID>(mobList.keySet());
    }

    public Spawner getMobSpawner(UUID uuid) {
        if (mobList.containsKey(uuid))
            return mobList.get(uuid);
        return null;
    }

}
