package minemaze;

import ch.aplu.jgamegrid.Location;

public interface Pushable {
    default boolean requiresBooster() { return false; }

    default Location.CompassDirection getPushDirection(Location from, Location to) {
        if (to.x > from.x) return Location.EAST;
        if (to.x < from.x) return Location.WEST;
        if (to.y > from.y) return Location.SOUTH;
        if (to.y < from.y) return Location.NORTH;
        return Location.EAST; // Default
    }

    default boolean pushBy(Pusher pusher, MineMaze board){

        if (requiresBooster()) {
            if (!pusher.isBoosterActive()) pusher.activateBoosterIfNeeded();
            if (!pusher.isBoosterActive() || pusher.getBoosterCharges() == 0) {
                return false;
            }
        }

        // Calculate where the object should be pushed to
        Location at = getLocation();
        Location.CompassDirection dir = getPushDirection(pusher.getLocation(), at);
        Location next = at.getNeighbourLocation(dir);

        // Set object direction to match push direction
        setDirection(dir);

        // Check if object can be pushed to destination
        if (!board.isCellFreeForPush(next)) return false;

        // Move the object to its destination
        // plus pushable-specific behavior
        onPushedInto(board, at, next);

        // Consume booster if we used it successfully
        if (requiresBooster()) {
            pusher.consumeBoosterCharge();
        }

        board.refresh();
        return true;
    }

    void onPushedInto(MineMaze board, Location from, Location to);

    Location getLocation();
    void setDirection(Location.CompassDirection dir);
}