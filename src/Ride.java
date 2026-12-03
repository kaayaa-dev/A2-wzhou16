// Ride

/**
 * Represents a staffed ride that needs waiting visitors and can close for inspection.
 */
public final class Ride extends Attraction implements Inspectable {
    private final InspectionState inspection = new InspectionState();

    /**
     * Creates a ride with an empty queue.
     *
     * @param id the attraction ID, which must contain text
     * @param name the ride name, which must contain text
     * @param capacity the positive number of riders allowed per cycle
     */
    public Ride(String id, String name, int capacity) {
        super(id, name, capacity);
    }

    // Checks for an active inspection, a missing operator or an empty waiting line.
    @Override
    protected String getCycleRefusalReason() {
        if (isUnderInspection()) {
            return "ride is closed for inspection";
        }
        if (getOperator() == null) {
            return "no operator is assigned";
        }
        if (!hasWaitingVisitors()) {
            return "ride queue is empty";
        }
        return null;
    }

    /**
     * Closes the ride and starts an inspection if one is not in progress.
     *
     * @return {@code true} if an inspection started
     */
    @Override
    public boolean beginInspection() {
        return inspection.begin(getName());
    }

    /**
     * Reports whether the ride is closed for an inspection.
     *
     * @return {@code true} while an inspection is in progress
     */
    @Override
    public boolean isUnderInspection() {
        return inspection.isUnderInspection();
    }

    /**
     * Records the result of an active inspection and reopens the ride.
     *
     * @param inspector the staff member who performed the inspection
     * @param passed {@code true} if the ride passed its inspection
     * @throws IllegalStateException if an inspection is not in progress
     */
    @Override
    public void finishInspection(Staff inspector, boolean passed) {
        inspection.finish(getName(), inspector, passed);
    }

    /**
     * Gets the result of the most recent completed inspection.
     *
     * @return the last result, or a message if no inspection has been completed
     */
    @Override
    public String getLastInspectionResult() {
        return inspection.getLastResult();
    }

}