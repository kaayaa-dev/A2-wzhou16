// Inspectable

/**
 * Defines the inspection behaviour shared by facilities and rides.
 */
public interface Inspectable {
    /**
     * Returns the name to use when reporting an inspection.
     *
     * @return the inspectable object's name
     */
    String getName();

    /**
     * Closes the object and starts an inspection.
     *
     * @return whether a new inspection began
     */
    boolean beginInspection();

    /**
     * Reports whether the object is currently closed for inspection.
     *
     * @return whether an inspection is in progress
     */
    boolean isUnderInspection();

    /**
     * Reports whether a failed inspection is keeping the facility out of service.
     *
     * @return whether a successful reinspection is required
     */
    boolean isSuspended();

    /**
     * Stores the outcome and ends the ongoing inspection.
     *
     * @param inspector employee responsible for the inspection
     * @param passed outcome of the inspection
     */
    void finishInspection(Staff inspector, boolean passed);

    /**
     * Returns the most recent completed inspection outcome.
     *
     * @return a description of the outcome, or a message if none has been completed
     */
    String getLastInspectionResult();
}