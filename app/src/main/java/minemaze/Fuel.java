package minemaze;

import ch.aplu.jgamegrid.Actor;
import ch.aplu.jgamegrid.GameGrid;
import ch.aplu.jgamegrid.Location;

import java.util.List;

public class Fuel extends Actor {
    static final String SPRITE_FILE = "sprites/fuel.png";
    public static final int DEFAULT_AMOUNT = 100;

    public Fuel() {
        super(SPRITE_FILE);   // <- point to your fuel sprite
    }
}
