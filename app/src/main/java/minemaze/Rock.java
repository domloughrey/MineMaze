package minemaze;

import ch.aplu.jgamegrid.Location;

public class Rock extends Obstacle implements Pushable {
    static final String SPRITE_FILE = "sprites/rock.png";

    public Rock() {
        super(SPRITE_FILE);
    }

    @Override
    public boolean isDestructible() { return true; }

    @Override
    public boolean requiresBooster() { return true; }

    @Override
    public void onPushedInto(MineMaze board, Location from, Location to) {
        setLocation(to);
    }
}
