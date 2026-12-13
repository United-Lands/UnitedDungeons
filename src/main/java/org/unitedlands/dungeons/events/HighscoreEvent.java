package org.unitedlands.dungeons.events;

import org.unitedlands.dungeons.classes.Dungeon;
import org.unitedlands.dungeons.classes.HighScore;

public class HighscoreEvent extends DungeonEvent {

    private final HighScore highscore;
    private final Integer placement;

    public HighscoreEvent(Dungeon dungeon, HighScore highscore, Integer placement) {
        super(dungeon);
        this.highscore = highscore;
        this.placement = placement;
    }

    public HighScore getHighscore() {
        return highscore;
    }

    public Integer getPlacement() {
        return placement;
    }

}
