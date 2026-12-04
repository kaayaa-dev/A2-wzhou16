// Visitor

import java.util.Comparator;

/**
 * Represents a park guest. Identity uses ID and the natural order uses age.
 */
public final class Visitor extends Person implements Comparable<Visitor> {
    static final int DEFAULT_HEIGHT_CM = 160;
    static final int MAX_HEIGHT_CM = 300;
    private String ticketType;
    private int heightCm;
    private final boolean healthWarning;
    private boolean measurementsLocked;

    /**
     * Orders visitors by name, with the smaller ID first when names are equal.
     */
    public static final Comparator<Visitor> BY_NAME_THEN_ID = new VisitorNameComparator();

    /**
     * Creates a visitor with a ticket, a default height of 160 cm and no health warning.
     *
     * @param id the positive numeric visitor ID
     * @param name the visitor's name, which must contain text
     * @param age the visitor's age in years, from 0 through 120
     * @param ticketType the visitor's ticket type, which must contain text
     */
    public Visitor(int id, String name, int age, String ticketType) {
        this(id, name, age, ticketType, DEFAULT_HEIGHT_CM, false);
    }

    /**
     * Creates a visitor with measurements and a health declaration.
     *
     * @param id the positive visitor ID
     * @param name the visitor's nonblank name
     * @param age the age in years, from 0 through 120
     * @param ticketType the visitor's nonblank ticket type
     * @param heightCm the visitor's height in centimetres, from 1 through 300
     * @param healthWarning whether the visitor declares a health concern
     */
    public Visitor(int id, String name, int age, String ticketType, int heightCm, boolean healthWarning) {
        super(id, name, age);
        this.ticketType = requireText(ticketType, "Ticket type");
        this.heightCm = requireHeight(heightCm);
        this.healthWarning = healthWarning;
    }

    /**
     * Gets the height used for ride eligibility.
     *
     * @return the visitor's height in centimetres
     */
    public synchronized int getHeightCm() {
        return heightCm;
    }

    /**
     * Changes the visitor's height before first registration.
     *
     * @param heightCm the new height in centimetres, from 1 through 300
     * @throws IllegalStateException if the measurements are locked
     */
    public synchronized void setHeightCm(int heightCm) {
        int validatedHeight = requireHeight(heightCm);
        checkMeasurementChangeAllowed();
        int previous = this.heightCm;
        this.heightCm = validatedHeight;
        System.out.println("[UPDATE] Visitor " + getId() + " height: " + previous + " -> " + heightCm + " cm.");
    }

    /**
     * Reports whether a queue entry should display a health warning.
     *
     * @return whether this visitor has declared a health concern
     */
    public boolean hasHealthWarning() {
        return healthWarning;
    }

    static int requireHeight(int heightCm) {
        if (heightCm < 1 || heightCm > MAX_HEIGHT_CM) {
            throw new IllegalArgumentException("Height must be between 1 and " + MAX_HEIGHT_CM + " cm.");
        }
        return heightCm;
    }

    synchronized void lockMeasurements() {
        measurementsLocked = true;
    }

    @Override
    void checkMeasurementChangeAllowed() {
        if (measurementsLocked) {
            throw new IllegalStateException("Visitor " + getId() + " has locked age and height since first registration.");
        }
    }

    boolean sameProfile(Visitor other) {
        return getId() == other.getId() && getName().equals(other.getName()) && getAge() == other.getAge()
                && getHeightCm() == other.getHeightCm() && healthWarning == other.healthWarning
                && getTicketType().equals(other.getTicketType());
    }

    /**
     * Gets the visitor's current ticket type.
     *
     * @return the ticket type
     */
    public synchronized String getTicketType() {
        return ticketType;
    }

    /**
     * Updates the visitor's ticket type.
     *
     * @param ticketType the new ticket type, which must contain text
     */
    public synchronized void setTicketType(String ticketType) {
        String previous = this.ticketType;
        this.ticketType = requireText(ticketType, "Ticket type");
        System.out.println("[UPDATE] Visitor " + getId() + " ticket: " + previous + " -> " + this.ticketType + ".");
    }

    /**
     * Compares ages for sorting from youngest to oldest. Two visitors of the same age tie.
     *
     * @param other the visitor to compare with
     * @return a negative value if younger, zero if the same age, or a positive value if older
     */
    @Override
    public int compareTo(Visitor other) {
        return getAge() - other.getAge();
    }

    /**
     * Checks whether another object represents a visitor with the same ID.
     *
     * @param other the object to compare with
     * @return {@code true} if the other object is a visitor with the same ID
     */
    @Override
    public boolean equals(Object other) {
        return other instanceof Visitor && getId() == ((Visitor) other).getId();
    }

    /**
     * Uses the visitor's ID so equal visitors have the same hash code.
     *
     * @return the numeric visitor ID
     */
    @Override
    public int hashCode() {
        return getId();
    }

    /**
     * Formats the visitor's details for display.
     *
     * @return the visitor ID, name, age, height, health declaration and ticket type as text
     */
    @Override
    public synchronized String toString() {
        return "Visitor{id=" + getId() + ", name=" + getName() + ", age=" + getAge()
                + ", heightCm=" + heightCm + ", healthWarning=" + healthWarning + ", ticket=" + ticketType + "}";
    }
}