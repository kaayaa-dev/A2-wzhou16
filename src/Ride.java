// Ride

/**
 * Represents a staffed ride that needs waiting visitors and can close for inspection.
 */
public final class Ride extends Attraction implements Inspectable {
    private final InspectionState inspection = new InspectionState();
    private int minimumAge;
    private int maximumAge;
    private int minimumHeightCm;

    /**
     * Creates a ride with an empty queue.
     *
     * @param id the attraction ID, which must contain text
     * @param name the ride name, which must contain text
     * @param capacity the positive number of riders allowed per cycle
     */
    public Ride(String id, String name, int capacity) {
        this(id, name, capacity, 0, Person.MAX_AGE, 1);
    }

    /**
     * Creates a ride with inclusive age limits and a minimum height.
     *
     * @param id the attraction ID
     * @param name the ride name
     * @param capacity the positive number of riders per cycle
     * @param minimumAge the youngest eligible age
     * @param maximumAge the oldest eligible age
     * @param minimumHeightCm the shortest eligible height in centimetres
     */
    public Ride(String id, String name, int capacity, int minimumAge, int maximumAge, int minimumHeightCm) {
        super(id, name, capacity);
        applyEligibilityRules(minimumAge, maximumAge, minimumHeightCm);
    }

    /**
     * Replaces the rules for future queue entries.
     *
     * @param minimumAge the youngest eligible age, at least 0
     * @param maximumAge the oldest eligible age, at most 120
     * @param minimumHeightCm the shortest eligible height in centimetres, from 1 through 300
     */
    public void setEligibilityRules(int minimumAge, int maximumAge, int minimumHeightCm) {
        Park park = getPark();
        if (park == null) {
            synchronized (this) {
                park = getPark();
                if (park == null) {
                    updateEligibilityRules(minimumAge, maximumAge, minimumHeightCm);
                    return;
                }
            }
        }
        synchronized (park) {
            updateEligibilityRules(minimumAge, maximumAge, minimumHeightCm);
        }
    }

    private synchronized void updateEligibilityRules(int minimumAge, int maximumAge, int minimumHeightCm) {
        String previous = eligibilitySummary();
        applyEligibilityRules(minimumAge, maximumAge, minimumHeightCm);
        System.out.println("[UPDATE] " + getId() + " eligibility: " + previous + " -> " + eligibilitySummary() + ".");
    }

    private String eligibilitySummary() {
        return "ages " + minimumAge + " to " + maximumAge + ", minimum height " + minimumHeightCm + " cm";
    }

    private void applyEligibilityRules(int minimumAge, int maximumAge, int minimumHeightCm) {
        validateEligibilityRules(minimumAge, maximumAge, minimumHeightCm);
        this.minimumAge = minimumAge;
        this.maximumAge = maximumAge;
        this.minimumHeightCm = minimumHeightCm;
    }

    static void validateEligibilityRules(int minimumAge, int maximumAge, int minimumHeightCm) {
        Person.requireAge(minimumAge);
        Person.requireAge(maximumAge);
        if (minimumAge > maximumAge) {
            throw new IllegalArgumentException("Minimum age cannot exceed maximum age.");
        }
        Visitor.requireHeight(minimumHeightCm);
    }

    /**
     * Gets the lower age limit for new queue entries.
     *
     * @return the youngest eligible age
     */
    public synchronized int getMinimumAge() {
        return minimumAge;
    }

    /**
     * Gets the upper age limit for new queue entries.
     *
     * @return the oldest eligible age
     */
    public synchronized int getMaximumAge() {
        return maximumAge;
    }

    /**
     * Gets the height limit for new queue entries.
     *
     * @return the minimum eligible height in centimetres
     */
    public synchronized int getMinimumHeightCm() {
        return minimumHeightCm;
    }

    @Override
    protected synchronized String getQueueRefusalReason(Visitor visitor) {
        int age = visitor.getAge();
        if (age < minimumAge || age > maximumAge) {
            return "age " + age + " is outside " + minimumAge + " to " + maximumAge;
        }
        int height = visitor.getHeightCm();
        if (height < minimumHeightCm) {
            return "height " + height + " cm is below " + minimumHeightCm + " cm";
        }
        return null;
    }

    // Checks for an active inspection, a missing operator or an empty waiting line.
    @Override
    protected String getCycleRefusalReason() {
        if (isUnderInspection()) {
            return "ride is closed for inspection";
        }
        if (isSuspended()) {
            return "ride is suspended after a failed inspection";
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
    public synchronized boolean beginInspection() {
        return inspection.begin(getId() + " (" + getName() + ")");
    }

    /**
     * Reports whether the ride is closed for an inspection.
     *
     * @return {@code true} while an inspection is in progress
     */
    @Override
    public synchronized boolean isUnderInspection() {
        return inspection.isUnderInspection();
    }

    @Override
    public synchronized boolean isSuspended() {
        return inspection.isSuspended();
    }

    /**
     * Records the result and opens the ride only if it passed.
     *
     * @param inspector the staff member who performed the inspection
     * @param passed {@code true} if the ride passed its inspection
     * @throws IllegalStateException if an inspection is not in progress
     */
    @Override
    public synchronized void finishInspection(Staff inspector, boolean passed) {
        inspection.finish(getId() + " (" + getName() + ")", inspector, passed);
    }

    /**
     * Gets the result of the most recent completed inspection.
     *
     * @return the last result, or a message if no inspection has been completed
     */
    @Override
    public synchronized String getLastInspectionResult() {
        return inspection.getLastResult();
    }

    // Restores the saved inspection fields of a newly reconstructed ride.
    void restoreInspection(boolean closed, boolean suspended, String lastResult) {
        inspection.restore(closed, suspended, lastResult);
    }
}