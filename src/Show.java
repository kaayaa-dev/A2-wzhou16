// Show

/**
 * Represents a park performance.
 */
public final class Show extends Attraction {
    /**
     * Creates a show with an empty queue.
     *
     * @param id the attraction ID, which must contain text
     * @param name the show name, which must contain text
     * @param capacity the positive number of seats available per show
     */
    public Show(String id, String name, int capacity) {
        super(id, name, capacity);
    }

}