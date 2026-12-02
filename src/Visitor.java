// Visitor

import java.util.Comparator;

/**
 * Represents a park guest. Identity uses ID and the natural order uses age.
 */
public final class Visitor extends Person implements Comparable<Visitor> {
    private String ticketType;

    /**
     * Orders visitors by name, with the smaller ID first when names are equal.
     */
    public static final Comparator<Visitor> BY_NAME_THEN_ID = new VisitorNameComparator();

    /**
     * Creates a visitor with a specified ticket type.
     *
     * @param id the positive numeric visitor ID
     * @param name the visitor's name, which must contain text
     * @param age the visitor's age in years, which must be nonnegative
     * @param ticketType the visitor's ticket type, which must contain text
     */
    public Visitor(int id, String name, int age, String ticketType) {
        super(id, name, age);
        this.ticketType = requireText(ticketType, "Ticket type");
    }

    /**
     * Gets the visitor's current ticket type.
     *
     * @return the ticket type
     */
    public String getTicketType() {
        return ticketType;
    }

    /**
     * Updates the visitor's ticket type.
     *
     * @param ticketType the new ticket type, which must contain text
     */
    public void setTicketType(String ticketType) {
        this.ticketType = requireText(ticketType, "Ticket type");
        System.out.println("Visitor " + getId() + " changed ticket type to " + this.ticketType + ".");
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
     * @return the visitor ID, name, age and ticket type as text
     */
    @Override
    public String toString() {
        return "Visitor{id=" + getId() + ", name=" + getName() + ", age=" + getAge()
                + ", ticket=" + ticketType + "}";
    }
}
