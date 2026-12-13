package org.unitedlands.dungeons.events;

import org.bukkit.entity.Player;
import org.unitedlands.dungeons.classes.Dungeon;

public abstract class PlayerDungeonEvent extends DungeonEvent {

    private final Player player;

    public PlayerDungeonEvent(Dungeon dungeon, Player player) {
        super(dungeon);
        this.player = player;
    }

    public Player getPlayer() {
        return player;
    }

}
