package minemaze;

import ch.aplu.jgamegrid.*;

import java.awt.*;
import java.util.*;
import java.util.List;
import java.util.Properties;

public class MineMaze extends GameGrid implements GGMouseListener {

    public enum ElementType {
        OUTSIDE("Outside", ' '), EMPTY("Empty", '.'), BORDER("Border", 'x'),
        PUSHER("Pusher", 'P'), ORE("Ore", '*'), BOULDER("Boulder", 'r'), TARGET("Target", 'o'),
        BOMB_MARKER("BombMarker", 'm'), BOOSTER("Booster", 'b'), HARD_ROCK("HardRock", 'h'),
        BOMBER("Bomber", 'B');
        private final String shortType;
        private final char mapElement;

        ElementType(String shortType, char mapElement) {
            this.shortType = shortType;
            this.mapElement = mapElement;
        }

        public String getShortType() {
            return shortType;
        }

        public char getMapElement() {
            return mapElement;
        }
    }

    public class Target extends Actor {
        public Target() {
            super("sprites/target.gif");
        }
    }

    private class Wall extends Actor {
        public Wall() {
            super("sprites/wall.png");
        }
    }

    public class BombMarker extends Actor {
        public BombMarker() {
            super("sprites/bomb_marker.png");
        }
    }

    public static final String BOMB_COMMAND = "Bomb";


    // ------------- End of inner classes ------
    //
    private final MapGrid grid;
    private final int nbHorzCells;
    private final int nbVertCells;
    private final Color borderColor = new Color(100, 100, 100);
    private Ore[] ores;
    private Pusher pusher;
    private Bomber bomber;
    private boolean isFinished = false;
    private final boolean isAutoMode;
    private double gameDuration;
    private final List<String> pusherControls;
    private final List<String> bomberControls;
    private final StringBuilder logResult = new StringBuilder();
    private final int oresWinning;
    private int oresCollected;
    private final int maxNumberOfBombs;
    private final int initialFuelAmount;

    public MineMaze(Properties properties, MapGrid grid) {
        super(grid.getNbHorzCells(), grid.getNbVertCells(), 30, false);
        this.grid = grid;
        nbHorzCells = grid.getNbHorzCells();
        nbVertCells = grid.getNbVertCells();

        isAutoMode = properties.getProperty("movement.mode").equals("auto");
        gameDuration = Integer.parseInt(properties.getProperty("duration"));
        setSimulationPeriod(Integer.parseInt(properties.getProperty("simulationPeriod")));
        String pusherMovementsStr = properties.getProperty("pusher.movements", "");
        String bomberMovementsStr = properties.getProperty("bomber.movements", "");
        oresWinning = Integer.parseInt(properties.getProperty("ores.winning"));
        maxNumberOfBombs = Integer.parseInt(properties.getProperty("bomb.max"));
        String oreLocations = properties.getProperty("ore.locations");
        String fuelLocations = properties.getProperty("fuel.locations");
        String boosterLocations = properties.getProperty("booster.locations");
        initialFuelAmount = Integer.parseInt(properties.getProperty("fuel.initial")); // Used to set the initial amount of fuel for pusher

        drawExtraActors(oreLocations, fuelLocations, boosterLocations);

        pusherControls = pusherMovementsStr.isEmpty() ? new ArrayList<>() :
                Arrays.asList(pusherMovementsStr.split(";"));
        bomberControls = bomberMovementsStr.isEmpty() ? new ArrayList<>() :
                Arrays.asList(bomberMovementsStr.split(";"));
    }

    /**
     * The main method to run the game
     *
     * @param isDisplayingUI
     * @return
     */
    public String runApp(boolean isDisplayingUI) {
        GGBackground bg = getBg();
        drawBoard(bg);
        drawActors();
        Font myFont = new Font("Arial", Font.BOLD, 14);
        bg.setFont(myFont);
        // draw static HUD bits here
        bg.setPaintColor(Color.BLACK);
        int x = 10, y = 20;
        bg.drawText("PUSHER:", new Point(x, y));
        bg.drawText("Fuel: ", new Point(x + 70, y) );
        bg.drawText("Durability: 0", new Point(x + 140, y));

        // snapshot the clean background + static HUD
        drawControlsHelp(bg);
        bg.save();

        addMouseListener(this, GGMouse.lPress | GGMouse.rPress);

        if (isDisplayingUI) {
            show();
        }

        if (isAutoMode) {
            doRun();
        }

        double ONE_SECOND = 1000.0;
        while (oresCollected < oresWinning && gameDuration >= 0) {
            try {
                Thread.sleep(simulationPeriod);

                // Tick all bombs
                for (Actor a : getActors(Bomb.class)) {
                    ((Bomb) a).tick();
                }

                double minusDuration = (simulationPeriod / ONE_SECOND);
                gameDuration -= minusDuration;
                String title = generateGameTitle(gameDuration);
                setTitle(title);
                if (isAutoMode) {
                    // Execute auto movements based on indices
                    for (Machine m : List.of(pusher, bomber)) {
                        m.autoMoveNext(this);
                        executeNextStep(m);   // unified stepper
                    }
                } else {
                    // Execute path-guided movement
                    for (Machine m : List.of(pusher, bomber)) {
                        if (m == bomber) {
                            bomber.manualMode(this);
                        }
                        executeNextStep(m);
                    }
                }
                updateLogResult();

                // Update status display
                updateStatusDisplay();
            } catch (InterruptedException e) {
                throw new RuntimeException(e);
            }
        }

        doPause();

        if (oresCollected == oresWinning) {
            setTitle("Mission Complete. Well done!");
            logResult.append("You won");
        } else if (gameDuration < 0) {
            setTitle("Mission Failed. You ran out of time");
            logResult.append("You lost");
        }

        isFinished = true;
        return logResult.toString();
    }

    /**
     * Transform the list of actors to a string of location for a specific kind of actor.
     *
     * @param actors
     * @return
     */
    private String actorLocations(List<Actor> actors) {
        StringBuilder stringBuilder = new StringBuilder();
        boolean hasAddedColon = false;
        boolean hasAddedLastComma = false;
        for (int i = 0; i < actors.size(); i++) {
            Actor actor = actors.get(i);
            if (actor.isVisible()) {
                if (!hasAddedColon) {
                    stringBuilder.append(":");
                    hasAddedColon = true;
                }
                stringBuilder.append(actor.getX() + "-" + actor.getY());
                stringBuilder.append(",");
                hasAddedLastComma = true;
            }
        }
        if (hasAddedLastComma) {
            stringBuilder.replace(stringBuilder.length() - 1, stringBuilder.length(), "");
        }
        return stringBuilder.toString();
    }

    private void drawExtraActors(String oreLocationString, String fuelLocationString, String boosterLocationString) {
        String[] oreLocations = oreLocationString.split(";");
        ores = new Ore[oreLocations.length];
        for (int i = 0; i < oreLocations.length; i++) {
            String[] coordinates = oreLocations[i].split("-");
            ores[i] = new Ore();
            addActor(ores[i], new Location(Integer.parseInt(coordinates[0]), Integer.parseInt(coordinates[1])));
        }

        String[] fuelLocations = fuelLocationString.split(";");
        for (int i = 0; i < fuelLocations.length; i++) {
            String[] coordinates = fuelLocations[i].split("-");
            addActor(new Fuel(), new Location(Integer.parseInt(coordinates[0]), Integer.parseInt(coordinates[1])));
        }

        String[] boosterLocations = boosterLocationString.split(";");
        for (int i = 0; i < boosterLocations.length; i++) {
            String[] coordinates = boosterLocations[i].split("-");
            addActor(new Booster(), new Location(Integer.parseInt(coordinates[0]), Integer.parseInt(coordinates[1])));
        }
    }

    /**
     * Draw all different actors on the board: pusher, ore, target, rock, clay, bulldozer, excavator
     */
    private void drawActors() {
        int targetIndex = 0;

        for (int y = 0; y < nbVertCells; y++) {
            for (int x = 0; x < nbHorzCells; x++) {
                Location location = new Location(x, y);
                ElementType a = grid.getCell(location);
                if (a == ElementType.PUSHER) {
                    pusher = new Pusher(initialFuelAmount);
                    addActor(pusher, location);
                    pusher.setupPusher(isAutoMode, pusherControls);
                }
                if (a == ElementType.TARGET) {
                    addActor(new Target(), location);
                }

                if (a == ElementType.BOULDER) {
                    addActor(new Rock(), location);
                }

                if (a == ElementType.BOOSTER) {
                    addActor(new Booster(), location);
                }

                if (a == ElementType.HARD_ROCK) {
                    addActor(new HardRock(), location);
                }

                if (a == ElementType.BOMBER) {
                    bomber = new Bomber(maxNumberOfBombs);
                    addActor(bomber, location);
                    bomber.setupBomber(bomberControls, location);
                }
            }
        }

        setPaintOrder(Target.class);
    }

    // Bomb marker handling
    private BombMarker bombMarker;

    public BombMarker getBombMarker() {
        return bombMarker;
    }

    public void removeBombMarker() {
        if (bombMarker != null) {
            removeActor(bombMarker);
            bombMarker = null;
            refresh();
        }
    }

    // Place bomb marker only
    private void placeBombMarker(Location location) {
        if (bomber == null) return;

        if (bomber.getTotalBombsPlaced() >= maxNumberOfBombs) {
            System.out.println("No bombs left!");
            return;
        }

        // Bomber must be idle
        if (bomber.getState() != Bomber.State.IDLE) {
            System.out.println("Bomber is busy!");
            return;
        }

        // Check if there is an active bomb already
        if (!getActors(Bomb.class).isEmpty()) {
            System.out.println("Active bomb already exists!");
            return;
        }

        // Remove any existing marker first
        if (bombMarker != null) {
            removeActor(bombMarker);
        }

        bombMarker = new BombMarker();
        addActor(bombMarker, location);
        refresh();
    }

    /**
     * Draw the basic board with outside color and border color
     *
     * @param bg
     */

    private void drawBoard(GGBackground bg) {
        bg.clear(new Color(230, 230, 230));
        bg.setPaintColor(Color.darkGray);
        for (int y = 0; y < nbVertCells; y++) {
            for (int x = 0; x < nbHorzCells; x++) {
                Location location = new Location(x, y);
                ElementType a = grid.getCell(location);
                if (a != ElementType.OUTSIDE) {
                    bg.fillCell(location, Color.lightGray);
                }
                if (a == ElementType.BORDER)  // Border
                    bg.fillCell(location, borderColor);
            }
        }
    }

    public boolean mouseEvent(GGMouse mouse) {
        Location location = toLocationInGrid(mouse.getX(), mouse.getY());

        if (mouse.getEvent() == GGMouse.lPress) {
            // Left click: Guide pusher movement (straight lines only)
            guideMovableToLocation(location, pusher);
        } else if (mouse.getEvent() == GGMouse.rPress) {
            // Right click: Place bomb marker at tile
            placeBombMarker(location); // Only place if bombs left
        }

        return true;
    }

    public void guideMovableToLocation(Location target, Machine machine) {
        if (machine == null || isFinished ) { return; }
        if (machine instanceof Pusher p && p.getFuelLevel() == 0) { return; }

        Location machineLocation = machine.getLocation();
        machine.pathClear();
        machine.resetPath();

        // Guide on X axis
        if(machineLocation.x != target.x) {
            int dx = target.x > machineLocation.x ? 1 : -1;
            for (int x = machineLocation.x + dx; x != target.x + dx; x += dx) {
                Location step = new Location(x, machineLocation.y);
                Rock rock = (Rock) getOneActorAt(step, Rock.class);
                if (canMove(step)) {
                    machine.addStep(step);
                } else if (rock != null && machine instanceof Pusher p) {
                    // compute push direction using the previous tile on this leg
                    Location from = new Location(x - dx, machineLocation.y);
                    Location.CompassDirection dir = rock.getPushDirection(from, step);
                    Location rockDest = step.getNeighbourLocation(dir);

                    boolean hasBooster = p.isBoosterActive() || p.hasBoosterReady();
                    if (hasBooster && isCellFreeForPush(rockDest)) {
                        machine.addStep(step);  // plan to step into the rock
                    } else {
                        break; // blocked (no booster or rock can't move)
                    }
                } else {
                    break; // Stop if path is blocked
                }
            }
        }

        // Guide on Y axis
        Location lastHorizontal = machine.getPath().isEmpty() ? machineLocation : machine.getPath().get(machine.getPathSize() - 1);
        if (lastHorizontal.y != target.y) {
            int dy = target.y > lastHorizontal.y ? 1 : -1;
            for (int y = lastHorizontal.y + dy; y != target.y + dy; y += dy) {
                Location step = new Location(lastHorizontal.x, y);
                Rock rock = (Rock) getOneActorAt(step, Rock.class);
                if (canMove(step)) {
                    machine.addStep(step);
                } else if (rock != null && machine instanceof Pusher p) {
                    Location from = new Location(machineLocation.x, y - dy);  // last free before 'step'
                    Location.CompassDirection dir = rock.getPushDirection(from, step);
                    Location rockDest = step.getNeighbourLocation(dir);

                    boolean hasBooster = p.isBoosterActive() || p.hasBoosterReady();
                    if (hasBooster && isCellFreeForPush(rockDest)) {
                        machine.addStep(step);
                    } else {
                        break;
                    }
                } else {
                    break; // Stop if path is blocked
                }
            }
        }
    }

    private void executeNextStep(Machine machine) {
        if (machine == null || !machine.hasMoreSteps()) return;

        Location next = machine.nextStep();
        Location cur  = machine.getLocation();

        // face movement direction
        if (next.x > cur.x)      machine.setDirection(Location.EAST);
        else if (next.x < cur.x) machine.setDirection(Location.WEST);
        else if (next.y > cur.y) machine.setDirection(Location.SOUTH);
        else if (next.y < cur.y) machine.setDirection(Location.NORTH);

        // Pusher Movement
        if (machine instanceof Pusher p) {
            System.out.println("Booster Active = " + p.isBoosterActive());
            boolean canStep = canMoveWithPushable(next, p);
            if (p.getFuelLevel() == 0) {
                machine.pathClear();   // can’t move with no fuel
                return;
            }
            if (canStep) {
                machine.setLocation(next);
                p.consumeFuel(1);                // consume 1 fuel
                Target t = (Target)getOneActorAt(machine.getLocation(), Target.class);
                if (t != null) { t.show(); }

                Fuel fuel = (Fuel) getOneActorAt(p.getLocation(), Fuel.class);
                if (fuel != null) {
                    p.addFuel(Fuel.DEFAULT_AMOUNT);
                    removeActor(fuel);
                }

                Booster boosterPickup = (Booster) getOneActorAt(p.getLocation(), Booster.class);
                if (boosterPickup != null && !p.isBoosterActive() && !p.hasBoosterReady()) {
                    p.collectBooster();              // sets boosterReady = true
                    removeActor(boosterPickup);
                }
                machine.advancePathIndex();
                refresh();
            } else {
                machine.pathClear();
                machine.resetPath();
                refresh();
            }

        // Bomber Movement
        } else if (machine instanceof Bomber b){
            boolean canStep = true; // default true for RETURNING
            if (b.getState() == Bomber.State.RETURNING) {
                if (!canMove(next)) {
                    machine.pathClear();
                    machine.resetPath();
                    refresh();
                    return; // Stop current movement; next tick will follow new path
                }
            } else {
                // Normal movement for other states
                canStep = canMove(next);
            }

            if (canStep) {
                machine.setLocation(next);
                machine.advancePathIndex();
                refresh();
            } else {
                machine.pathClear();
                machine.resetPath();
                refresh();
            }
        }
    }

    /**
     * Check if we can move the pusher into the location
     *
     * @param location
     * @return
     */
    private boolean canMove(Location location) {
        // Test if try to move into border, rock, wall, or heavy rock
        Color c = getBg().getColor(location);

        if (c.equals(borderColor)) return false;
        if (getOneActorAt(location, Wall.class)    != null) return false;
        if (getOneActorAt(location, Bomber.class)  != null) return false;
        return getOneActorAt(location, Obstacle.class) == null;
    }

    private boolean canMoveWithPushable(Location nextLocation, Pusher pusher) {
        Color c = getBg().getColor(nextLocation);
        if (c.equals(borderColor)) return false;

        List<Pushable> toPush = new ArrayList<>();

        // Check if location has impassable objects
        for (Actor actor : getActorsAt(nextLocation)) {
            if (actor instanceof Pushable pushable) {
                toPush.add(pushable);
            } else if (actor instanceof Fuel
                    || actor instanceof Booster
                    || actor instanceof Target) {
                // pickups / markers are pass through
            } else if (actor instanceof Obstacle) {
                // non-pushable obstacle present (e.g HardRock)
                return false;
            } else {
                // any other unexpected blocking actor -> block
                return false;
            }
        }
        // nothing to push -> free to move
        if (toPush.isEmpty()) return true;

        for (int i = toPush.size() - 1; i >= 0; i--) {
            Pushable p = toPush.get(i);
            boolean ok = p.pushBy(pusher, this);
            if (!ok) return false;   // if any push fails, movement is blocked
        }
        return true; // No obstacles, can move
    }

    /**
     * Cell is free for something to be pushed *into* (rock/ore).
     * Blocks: outside/border, walls, obstacles (HardRock/Boulder/etc.), pusher, bomber, ore.
     */
    // Previous methods: canOreMoveToLocation, canRockMoveToLocation
    public boolean isCellFreeForPush(Location destination) {
        if (!isWithinMapBounds(destination)) return false;
        if (getBg().getColor(destination).equals(borderColor)) return false;
        if (getOneActorAt(destination, Wall.class) != null) return false;
        if (getOneActorAt(destination, Obstacle.class) != null) return false;
        if (getOneActorAt(destination, Pusher.class) != null) return false;
        if (getOneActorAt(destination, Bomber.class) != null) return false;
        return getOneActorAt(destination, Ore.class) == null;
    }

    // Check if destination is valid
    // Was inside canOreMoveToLocation, canRockMoveToLocation methods
    private boolean isWithinMapBounds(Location location) {
        return !(location.x < 0 || location.x >= nbHorzCells ||
                location.y < 0 || location.y >= nbVertCells);
    }


    /**
     * The method will generate a log result for all the movements of all actors
     * The log result will be tested against our expected output.
     * Your code will need to pass all the 3 test suites with 9 test cases.
     */
    private void updateLogResult() {
        List<Actor> pushers = getActors(Pusher.class);
        List<Actor> ores = getActors(Ore.class);
        List<Actor> targets = getActors(Target.class);
        List<Actor> rocks = getActors(Rock.class);
        List<Actor> bombers = getActors(Bomber.class);
        List<Actor> bombMarkers = getActors(BombMarker.class);
        List<Actor> boosters = getActors(Booster.class);
        List<Actor> heavyRocks = getActors(HardRock.class);

        for (Machine m : List.of(pusher, bomber)) {
            logResult.append(m.getAutoMovementIndex() + "#");
        }

        // logResult.append(autoMovementIndex + "#");
        logResult.append(ElementType.PUSHER.getShortType()).append(actorLocations(pushers)).append("-Fuel:").append(pusher.getFuelLevel()).append("#");
        logResult.append(ElementType.ORE.getShortType()).append(actorLocations(ores)).append("#");
        logResult.append(ElementType.TARGET.getShortType()).append(actorLocations(targets)).append("#");
        logResult.append(ElementType.BOULDER.getShortType()).append(actorLocations(rocks)).append("#");
        logResult.append(ElementType.BOMBER.getShortType()).append(actorLocations(bombers)).append("#");
        logResult.append(ElementType.BOMB_MARKER.getShortType()).append(actorLocations(bombMarkers)).append("#");
        logResult.append(ElementType.BOOSTER.getShortType()).append(actorLocations(boosters)).append("#");
        logResult.append(ElementType.HARD_ROCK.getShortType()).append(actorLocations(heavyRocks));

        logResult.append("\n");
    }

    private String generateGameTitle(double timeLeft) {
        // Basic game info
        String title = String.format("Ores: %d/%d | Time: %.1fs",
                oresCollected, oresWinning, timeLeft);
        return title;
    }

    private void updateStatusDisplay() {
        if (pusher == null) return;
        GGBackground bg = getBg();
        bg.restore();

        // Clear previous status text area (top portion of the game)
        bg.setPaintColor(new Color(240, 240, 240)); // Light gray background

        // Draw status bars for pusher
        drawStatusBar(bg, 10, 20);
        drawBombCountdown(bg);
    }

    private void drawStatusBar(GGBackground bg, int x, int y) {
        bg.setPaintColor(Color.BLACK);

        // Fuel bar
        bg.drawText(" " + pusher.getFuelLevel(), new Point(x + 105, y));
        // Durability bar
        bg.drawText("Durability: 0", new Point(x + 140, y));

    }

    private void drawBombCountdown(GGBackground bg) {
        if (bomber == null) return;
        // Draw the updated bomb count
        bg.setPaintColor(Color.RED);
        int bombsLeft = maxNumberOfBombs - bomber.getTotalBombsPlaced();
        bg.drawText("BOMBS LEFT: " + bombsLeft, new Point(10, 45));
    }

    private void drawControlsHelp(GGBackground bg) {
        bg.setPaintColor(Color.DARK_GRAY);
        String controls = "Controls: Left Click=Guide Pusher";
        bg.drawText(controls, new Point(0, nbVertCells * 30 - 30)); // Bottom of screen
        String controls2 = "Right Click=Place Bomb";
        bg.drawText(controls2, new Point(0, nbVertCells * 30 - 15)); // Bottom of screen
    }

    public void removeObstacleAt(Location loc) {
        if (loc == null) return;

        // Remove Boulder
        Obstacle obstacle = (Obstacle) getOneActorAt(loc, Obstacle.class);
        if (obstacle != null && obstacle.isDestructible()) {
            removeActor(obstacle); // remove the boulder from the grid
        }

        // Refresh display
        refresh();
    }

    public void incrementOresCollected() {
        oresCollected++;
    }
}