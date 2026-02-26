package minemaze;

import ch.aplu.jgamegrid.Actor;

public abstract class Obstacle extends Actor {
    public Obstacle(String spriteFile) {
        super(false, spriteFile);
    }

    // Override in subclasses if breakable by bomb
    public boolean isDestructible() { return false; }
}
