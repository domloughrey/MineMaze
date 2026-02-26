package minemaze;

import ch.aplu.jgamegrid.Actor;
import ch.aplu.jgamegrid.Location;

import java.util.ArrayList;
import java.util.List;

public abstract class Machine extends Actor {
    private List<String> controls;
    private boolean finished = false;
    private List<Location> moveablePath = new ArrayList<>();;
    private int pathIndex = 0;
    private int autoMovementIndex = 0;

    protected Machine(String spritePath, boolean rotatable) {
        super(rotatable, spritePath);
    }

    // shared setup
    public void setupControls(List<String> controls) {
        this.controls = controls;
    }

    public boolean isFinished() { return finished; }
    public void markFinished() { this.finished = true; }

    // shared auto-driving
    public void autoMoveNext(MineMaze mineMaze) {
        if (finished || controls == null || autoMovementIndex >= controls.size()) return;

        String cmd = controls.get(autoMovementIndex);

        if (handleSpecialCommand(cmd, mineMaze)) {
            autoMovementIndex++;

            return;
        }

        String[] parts = cmd.split("-");
        if (parts.length == 2) {

            int x = Integer.parseInt(parts[0]);
            int y = Integer.parseInt(parts[1]);
            Location target = new Location(x, y);

            // mineMaze.guideToLocation(target, this);
            mineMaze.guideMovableToLocation(target, this);

        }
        autoMovementIndex++;
    }

    public void pathClear() {
        moveablePath.clear();
    }

    public void addStep(Location step) {
        moveablePath.add(step);
    }

    public int getAutoMovementIndex() { return autoMovementIndex; }
    public int getPathIndex() { return pathIndex; }
    public List<Location> getPath() { return moveablePath; }
    public int getPathSize() { return moveablePath.size(); }

    public void resetPath() { moveablePath.clear(); pathIndex = 0; }
    public void advancePathIndex() { pathIndex++; }
    public boolean hasMoreSteps() { return pathIndex < moveablePath.size(); }
    public Location nextStep() { return moveablePath.get(pathIndex); }


    /**
     * Subclasses override to process commands like "Bomb".
     * Return true if handled (so base does not treat it as coordinates).
     */
    protected boolean handleSpecialCommand(String cmd, MineMaze mineMaze) {
        return false;
    }
}
