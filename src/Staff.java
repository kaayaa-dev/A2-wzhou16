// Staff

import java.util.Objects;

/**
 * Represents an employee who can operate attractions and inspect facilities.
 */
public final class Staff extends Person {
    private String role;

    /**
     * Creates an employee with a role at the park.
     *
     * @param id the positive numeric staff ID
     * @param name the employee's name, which must contain text
     * @param age the employee's age in years, from 0 through 120
     * @param role the employee's role, which must contain text
     */
    public Staff(int id, String name, int age, String role) {
        super(id, name, age);
        this.role = requireText(role, "Role");
    }

    /**
     * Gets the employee's current role.
     *
     * @return the staff role
     */
    public String getRole() {
        return role;
    }

    /**
     * Updates the employee's role.
     *
     * @param role the new role, which must contain text
     */
    public void setRole(String role) {
        String previous = this.role;
        this.role = requireText(role, "Role");
        System.out.println("[UPDATE] Staff " + getId() + " role: " + previous + " -> " + this.role + ".");
    }

    // Compares the profile details for staff records with the same ID.
    boolean sameProfile(Staff other) {
        return getName().equals(other.getName()) && getAge() == other.getAge()
                && getRole().equals(other.getRole());
    }

    /**
     * Inspects a facility and records the supplied outcome. A failed facility stays closed.
     *
     * @param target the facility to inspect, which must not be null
     * @param passed {@code true} if the simulated inspection passes
     * @return {@code true} if the inspection was completed, or {@code false} if one was already in progress
     */
    public boolean inspect(Inspectable target, boolean passed) {
        Objects.requireNonNull(target, "Inspection target");
        if (!target.beginInspection()) {
            return false;
        }

        target.finishInspection(this, passed);
        return true;
    }

    /**
     * Formats the employee's details for display.
     *
     * @return the staff ID, name, age and role as text
     */
    @Override
    public String toString() {
        return "Staff{id=" + getId() + ", name=" + getName() + ", age=" + getAge()
                + ", role=" + role + "}";
    }
}