package minemaze;

import ch.aplu.jgamegrid.Actor;
import ch.aplu.jgamegrid.Location;

public class Bomb extends Actor {
    private final MineMaze game;
    private final Location location;
    private int countdown; // 6 ticks


    public Bomb(MineMaze game, Location loc) {
        super("sprites/bomb.png");
        this.game = game;
        this.location = loc;
        this.countdown = 6; // 6 game ticks until explosion
        setLocation(loc);

    }

    public void tick() {
        countdown--;
        if (countdown <= 0) {
            explode();
        }
    }

    private void explode() {
        // Example: remove ores or obstacles in adjacent cells
        Location[] neighbors = { location.getNeighbourLocation(Location.NORTH),
                location.getNeighbourLocation(Location.SOUTH),
                location.getNeighbourLocation(Location.EAST),
                location.getNeighbourLocation(Location.WEST) };

        for (Location n : neighbors) {
            game.removeObstacleAt(n);
        }

        removeSelf(); // remove the bomb actor
        game.refresh();
    }
}