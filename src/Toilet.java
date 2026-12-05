// Toilet

/**
 * Represents a toilet, an inspectable facility outside the attraction family.
 */
public final class Toilet implements Inspectable {
    private final String id;
    private String name;
    private final InspectionState inspection = new InspectionState();

    /**
     * Creates a toilet that is open for use.
     *
     * @param name the facility name, which must contain text
     */
    public Toilet(String name) {
        this(name, name);
    }

    /**
     * Creates a toilet with a separate facility ID and display name.
     *
     * @param id the nonblank facility ID
     * @param name the nonblank display name
     */
    public Toilet(String id, String name) {
        this.id = Person.requireText(id, "Toilet ID");
        this.name = Person.requireText(name, "Toilet name");
    }

    /**
     * Gets the park facility ID.
     *
     * @return the toilet ID
     */
    public String getId() {
        return id;
    }

    /**
     * Changes the display name.
     *
     * @param name the new nonblank display name
     */
    public synchronized void setName(String name) {
        String previous = this.name;
        this.name = Person.requireText(name, "Toilet name");
        System.out.println("[UPDATE] " + id + " name: " + previous + " -> " + this.name + ".");
    }

    /**
     * Gets the facility name for use in reports.
     *
     * @return the toilet's name
     */
    @Override
    public synchronized String getName() {
        return name;
    }

    /**
     * Closes the toilet and starts an inspection if one is not in progress.
     *
     * @return {@code true} if an inspection started
     */
    @Override
    public synchronized boolean beginInspection() {
        return inspection.begin(id);
    }

    /**
     * Reports whether the toilet is closed for an inspection.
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
     * Records the result and opens the toilet only if it passed.
     *
     * @param inspector the staff member who performed the inspection
     * @param passed {@code true} if the toilet passed its inspection
     * @throws IllegalStateException if an inspection is not in progress
     */
    @Override
    public synchronized void finishInspection(Staff inspector, boolean passed) {
        inspection.finish(id, inspector, passed);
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

    /**
     * Attempts to use the toilet and reports whether access is available.
     *
     * @return {@code true} if the toilet is open for use
     */
    public synchronized boolean tryUse() {
        if (isUnderInspection()) {
            System.out.println("[REFUSED] " + id + " cannot be used while closed for inspection.");
            return false;
        }
        if (isSuspended()) {
            System.out.println("[REFUSED] " + id + " cannot be used after a failed inspection.");
            return false;
        }
        System.out.println("[CHECK] " + id + " is open for use.");
        return true;
    }

    void restoreInspection(boolean underInspection, boolean suspended, String lastResult) {
        inspection.restore(underInspection, suspended, lastResult);
    }
}