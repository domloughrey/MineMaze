package minemaze;

import minemaze.Obstacle;

public class HardRock extends Obstacle {
    static final String SPRITE_FILE = "sprites/hard_rock.png";

    public HardRock() {
        super(SPRITE_FILE);
    }

    @Override
    public boolean isDestructible() { return true; }
}
