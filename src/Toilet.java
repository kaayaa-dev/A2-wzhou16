// Toilet

/**
 * Represents a toilet, an inspectable facility outside the attraction family.
 */
public final class Toilet implements Inspectable {
    private final String name;
    private final InspectionState inspection = new InspectionState();

    /**
     * Creates a toilet that is open for use.
     *
     * @param name the facility name, which must contain text
     */
    public Toilet(String name) {
        this.name = Person.requireText(name, "Toilet name");
    }

    /**
     * Gets the facility name for use in reports.
     *
     * @return the toilet's name
     */
    @Override
    public String getName() {
        return name;
    }

    /**
     * Closes the toilet and starts an inspection if one is not in progress.
     *
     * @return {@code true} if an inspection started
     */
    @Override
    public boolean beginInspection() {
        return inspection.begin(name);
    }

    /**
     * Reports whether the toilet is closed for an inspection.
     *
     * @return {@code true} while an inspection is in progress
     */
    @Override
    public boolean isUnderInspection() {
        return inspection.isUnderInspection();
    }

    /**
     * Records the result of an active inspection and reopens the toilet.
     *
     * @param inspector the staff member who performed the inspection
     * @param passed {@code true} if the toilet passed its inspection
     * @throws IllegalStateException if an inspection is not in progress
     */
    @Override
    public void finishInspection(Staff inspector, boolean passed) {
        inspection.finish(name, inspector, passed);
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

    /**
     * Attempts to use the toilet and reports whether access is available.
     *
     * @return {@code true} if the toilet is open for use
     */
    public boolean tryUse() {
        if (isUnderInspection()) {
            System.out.println(name + " cannot be used while closed for inspection.");
            return false;
        }
        System.out.println(name + " is open for use.");
        return true;
    }
}