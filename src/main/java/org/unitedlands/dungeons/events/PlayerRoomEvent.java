package org.unitedlands.dungeons.events;

import org.bukkit.entity.Player;
import org.unitedlands.dungeons.classes.Dungeon;
import org.unitedlands.dungeons.classes.Room;

public abstract class PlayerRoomEvent extends RoomEvent {

    private final Player player;

    public PlayerRoomEvent(Dungeon dungeon, Room room, Player player) {
        super(dungeon, room);
        this.player = player;
    }

    public Player getPlayer() {
        return player;
    }

}
