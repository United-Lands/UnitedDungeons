package org.unitedlands.dungeons.classes;

import java.util.ArrayList;
import java.util.Collection;
import java.util.Collections;
import java.util.HashSet;
import java.util.List;
import java.util.Objects;
import java.util.Set;
import java.util.UUID;
import java.util.stream.Collectors;

import org.bukkit.Bukkit;
import org.bukkit.entity.Player;

public class DungeonSession {

    private final Dungeon dungeon;

    private boolean sleeping = true;
    private int ticksWithoutPlayers = Integer.MAX_VALUE;
    private long sleepStartTime = 0L;
    private boolean dirty = false;

    private boolean locked = false;
    private long lockStartTime;
    private UUID partyLeader;
    private Set<UUID> lockedPlayers = new HashSet<>();

    private Collection<Player> playersInDungeon = new HashSet<>();
    private Set<UUID> playersInPullout = new HashSet<>();
    private long pulloutEndTime = 0L;

    public DungeonSession(Dungeon dungeon) {
        this.dungeon = dungeon;
    }

    public Dungeon getDungeon() {
        return dungeon;
    }

    public boolean isSleeping() {
        return sleeping;
    }

    public void setSleeping(boolean sleeping) {
        this.sleeping = sleeping;
    }

    public int getTicksWithoutPlayers() {
        return ticksWithoutPlayers;
    }

    public void setTicksWithoutPlayers(int ticksWithoutPlayers) {
        this.ticksWithoutPlayers = ticksWithoutPlayers;
    }

    public long getSleepStartTime() {
        return sleepStartTime;
    }

    public void setSleepStartTime(long sleepStartTime) {
        this.sleepStartTime = sleepStartTime;
    }

    public boolean isDirty() {
        return dirty;
    }

    public void setDirty(boolean dirty) {
        this.dirty = dirty;
    }

    public boolean isLocked() {
        return locked;
    }

    public long getLockStartTime() {
        return lockStartTime;
    }

    public long getLockEndTime() {
        if (!locked)
            return 0L;
        return lockStartTime + dungeon.getLockTime() * 1000;
    }

    public Long getRemainingLockTime() {
        if (!locked)
            return 0L;
        return getLockEndTime() - System.currentTimeMillis();
    }

    public void lock(Collection<UUID> playerIds) {
        lockedPlayers = new HashSet<>(playerIds);
        lockStartTime = System.currentTimeMillis();
        locked = true;
    }

    public void clearLock() {
        partyLeader = null;
        lockedPlayers = new HashSet<>();
        locked = false;
        lockStartTime = 0;
    }

    public UUID getPartyLeaderId() {
        return partyLeader;
    }

    public void setPartyLeader(UUID partyLeader) {
        this.partyLeader = partyLeader;
    }

    public boolean isPartyLeader(Player player) {
        return player.getUniqueId().equals(partyLeader);
    }

    public String getPartyLeaderName() {
        return partyLeader != null ? playerName(partyLeader) : null;
    }

    public boolean isPlayerLocked(Player player) {
        return lockedPlayers.contains(player.getUniqueId());
    }

    public void addLockedPlayer(UUID playerId) {
        lockedPlayers.add(playerId);
    }

    public void removeLockedPlayer(UUID playerId) {
        lockedPlayers.remove(playerId);
    }

    public Set<UUID> getLockedPlayerIds() {
        return Collections.unmodifiableSet(lockedPlayers);
    }

    public Collection<Player> getLockedPlayers() {
        return onlinePlayers(lockedPlayers);
    }

    public List<String> getLockedPlayerNames() {
        return lockedPlayers.stream().map(this::playerName).collect(Collectors.toList());
    }

    public boolean isPlayerInDungeon(Player player) {
        return playersInDungeon.contains(player);
    }

    public Collection<Player> getPlayersInDungeon() {
        return playersInDungeon;
    }

    public void setPlayersInDungeon(Collection<Player> playersInDungeon) {
        this.playersInDungeon = playersInDungeon != null ? playersInDungeon : new ArrayList<>();
    }

    public boolean isPlayerInPullout(Player player) {
        return isPulloutActive() && playersInPullout.contains(player.getUniqueId());
    }

    public Collection<Player> getPlayersInPullout() {
        if (!isPulloutActive())
            return new ArrayList<>();
        return onlinePlayers(playersInPullout);
    }

    public void startPullout(Set<UUID> players, long durationMillis) {
        playersInPullout = players != null ? players : new HashSet<>();
        pulloutEndTime = System.currentTimeMillis() + durationMillis;
    }

    public void clearPullout() {
        playersInPullout = new HashSet<>();
        pulloutEndTime = 0L;
    }

    private boolean isPulloutActive() {
        return System.currentTimeMillis() < pulloutEndTime;
    }

    private Collection<Player> onlinePlayers(Collection<UUID> playerIds) {
        return playerIds.stream().map(Bukkit::getPlayer).filter(Objects::nonNull).collect(Collectors.toList());
    }

    private String playerName(UUID playerId) {
        var name = Bukkit.getOfflinePlayer(playerId).getName();
        return name != null ? name : playerId.toString();
    }

}
