package minemaze;

import ch.aplu.jgamegrid.Location;

import java.util.List;

public class Bomber extends Machine {
    static final String SPRITE_FILE = "sprites/bomber.png";

    // bomber-specific
    private final int MAX_NUM_BOMBS;
    private int totalBombsPlaced = 0;
    private Location initialLocation;            // where we spawned

    //Manual Mode
    public enum State { IDLE, MOVING_TO_BOMB, PLACE_BOMB, RETURNING }
    private State state = State.IDLE;

    public Bomber(int MAX_BOMBS) {
        super(SPRITE_FILE, true);  // Rotatable
        MAX_NUM_BOMBS = MAX_BOMBS;
    }

    public void setupBomber(List<String> bomberControls, Location start) {
        setupControls(bomberControls);
        this.initialLocation = start;
    }

    @Override
    protected boolean handleSpecialCommand(String cmd, MineMaze mineMaze) {
        if (cmd.equalsIgnoreCase(MineMaze.BOMB_COMMAND)) {
            if (totalBombsPlaced < MAX_NUM_BOMBS) {
                Bomb bomb = new Bomb(mineMaze, getLocation());
                mineMaze.addActor(bomb, getLocation());
                totalBombsPlaced++;
                System.out.println("Placed bomb at: " + getLocation());
                gameGrid.refresh();
                return true;
            } else {
                System.out.println("Bomber has no bombs left!");
                return true; // command handled, but no bomb placed
            }
        }
        return false;
    }

    public void manualMode(MineMaze mineMaze) {
        MineMaze.BombMarker marker = mineMaze.getBombMarker();
        if (marker == null && state == State.IDLE) return;

        switch (state) {
            case IDLE:
                if (marker != null) {
                    state = State.MOVING_TO_BOMB;
                    System.out.println("Bomber: Moving to bomb marker " + marker.getLocation());
                    mineMaze.guideMovableToLocation(marker.getLocation(), this);
                }
                break;

            case MOVING_TO_BOMB:
                if (!hasMoreSteps()) {
                    // Either reached bomb or path blocked
                    if (markerRadius(getLocation(), marker.getLocation())) {
                        state = State.PLACE_BOMB;
                    } else {
                        System.out.println("Bomber stuck on way to bomb, recalculating...");
                        mineMaze.guideMovableToLocation(marker.getLocation(), this);
                    }
                }
                break;

            case PLACE_BOMB:
                Bomb bomb = new Bomb(mineMaze, this.getLocation());
                mineMaze.addActor(bomb, getLocation());
                mineMaze.removeBombMarker();
                totalBombsPlaced++;

                System.out.println("Bomber placed bomb at " + getLocation() + ", returning initialLocation...");
                mineMaze.guideMovableToLocation(initialLocation, this);
                state = State.RETURNING;
                break;

            case RETURNING:
                if (getLocation().equals(initialLocation)) {
                    System.out.println("Bomber returned initialLocation.");
                    state = State.IDLE;
                    pathClear();
                    resetPath();
                } else if (!hasMoreSteps()) {
                    System.out.println("Bomber path initialLocation exhausted, recalculating...");
                    mineMaze.guideMovableToLocation(initialLocation, this);
                }
                break;
        }
    }

    public int getTotalBombsPlaced() {
        return totalBombsPlaced;
    }

    public State getState() {
        return state;
    }
    public void setState(State newState) {
        state = newState;
    }

    private boolean markerRadius(Location a, Location b) {
        return Math.abs(a.x - b.x) + Math.abs(a.y - b.y) <= 1;
    }
}