package minemaze;

import java.util.List;

public class Pusher extends Machine {
    static final String SPRITE_FILE = "sprites/pusher.png";
    private int fuelLevel;
    private boolean boosterReady = false;   // has collected a booster but not activated yet
    private boolean boosterActive = false;  // booster is currently being used
    private int boosterCharges = 0;

    public Pusher(int initialFuelAmount) {
        super(SPRITE_FILE, true);  // Rotatable
        this.fuelLevel = initialFuelAmount;

    }

    public void setupPusher(boolean isAutoMode, List<String> pusherControls) {
        setupControls(pusherControls); // reuse base
    }

    // Fuel management
    public int getFuelLevel() {
        return fuelLevel;
    }
    public void consumeFuel(int amount) {
        fuelLevel =  fuelLevel - amount;
    }
    public void addFuel(int amount) {
        fuelLevel += amount;
    }

    // Booster management
    public void collectBooster() {
        if (!boosterActive && !boosterReady) {
            boosterReady = true;
            System.out.println("[Pusher] collectBooster -> boosterReady=true");
        } else {
            System.out.println("[Pusher] collectBooster ignored (active=" + boosterActive + ", ready=" + boosterReady + ")");
        }
    }

    public void activateBoosterIfNeeded() {
        if (boosterReady && !boosterActive) {
            boosterActive = true;
            boosterReady = false;
            boosterCharges = 3;   // spec: push up to 3 tiles
        }
    }

    public boolean isBoosterActive() {
        return boosterActive;
    }
    public boolean hasBoosterReady() {
        return boosterReady;
    }
    // remaining pushes while booster is active
    public int getBoosterCharges() {
        return boosterCharges;
    }

    // consume one charge after a successful boulder push
    public void consumeBoosterCharge() {
        if (boosterActive && boosterCharges > 0) {
            boosterCharges--;
            if (boosterCharges == 0) {
                boosterActive = false; // auto deactivate
            }
        }
    }
}

