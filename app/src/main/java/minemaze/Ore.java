package minemaze;

import ch.aplu.jgamegrid.Actor;
import ch.aplu.jgamegrid.Location;

public class Ore extends Actor implements Pushable {
    private static final String SPRITE_FILE = "sprites/ore.png";
    private static final int NB_SPRITES = 2;

    public Ore() {
        super(SPRITE_FILE, NB_SPRITES);
    }

    @Override
    public void onPushedInto(MineMaze board, Location from, Location to) {
        MineMaze.Target currentT = (MineMaze.Target) board.getOneActorAt(from, MineMaze.Target.class);
        if (currentT != null) {
            currentT.show();
            this.show(0);
        }

        setLocation(to);

        MineMaze.Target newT = (MineMaze.Target) board.getOneActorAt(to, MineMaze.Target.class);
        if (newT != null) {
            board.incrementOresCollected();
            hide();
        }
    }
}