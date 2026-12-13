package org.unitedlands.dungeons.events;

import org.unitedlands.dungeons.classes.Dungeon;
import org.unitedlands.dungeons.classes.Room;

public abstract class RoomEvent extends DungeonEvent {

    private final Room room;

    public RoomEvent(Dungeon dungeon, Room room) {
        super(dungeon);
        this.room = room;
    }

    public Room getRoom() {
        return room;
    }

}
