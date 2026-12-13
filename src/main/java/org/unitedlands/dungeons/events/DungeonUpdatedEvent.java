package org.unitedlands.dungeons.events;

import org.unitedlands.dungeons.classes.Dungeon;

public class DungeonUpdatedEvent extends DungeonEvent {

    public DungeonUpdatedEvent(Dungeon dungeon) {
        super(dungeon);
    }

}
