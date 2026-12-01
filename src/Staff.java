// Staff

import java.util.Objects;

/**
 * Represents an employee who can operate attractions and inspect facilities.
 */
public final class Staff extends Person {
    private String role;

    /**
     * Creates an employee and records their park role.
     *
     * @param id positive employee ID
     * @param name employee name
     * @param age employee age in years
     * @param role employee role
     */
    public Staff(int id, String name, int age, String role) {
        super(id, name, age);
        this.role = requireText(role, "Role");
    }

    /**
     * Returns the employee's current role.
     *
     * @return the role
     */
    public String getRole() {
        return role;
    }

    /**
     * Assigns a different role to this employee.
     *
     * @param role nonblank role
     */
    public void setRole(String role) {
        this.role = requireText(role, "Role");
        System.out.println("Staff " + getId() + " changed role to " + this.role + ".");
    }

    /**
     * Inspects any object that honours the {@link Inspectable} contract.
     *
     * <p>The object is closed for the duration of the inspection and is
     * reopened with the recorded outcome. This method deliberately takes
     * the interface type so a ride and a toilet can be inspected through
     * exactly the same call.</p>
     *
     * @param target facility to inspect
     * @param passed simulated outcome of the inspection
     * @return whether the inspection was performed
     * @throws NullPointerException if {@code target} is null
     */
    public boolean inspect(Inspectable target, boolean passed) {
        Objects.requireNonNull(target, "Inspection target");
        System.out.println(getName() + " is inspecting " + target.getName() + ".");

        if (!target.beginInspection()) {
            System.out.println(getName() + " could not start the inspection of "
                    + target.getName() + " because it is already under inspection.");
            return false;
        }

        System.out.println(target.getName() + " is closed: " + target.isUnderInspection());
        target.finishInspection(this, passed);
        System.out.println(target.getName() + " inspection finished. Result: "
                + target.getLastInspectionResult() + ".");
        return true;
    }

    /**
     * Formats all employee details for the console.
     *
     * @return a readable description of the employee
     */
    @Override
    public String toString() {
        return "Staff{id=" + getId() + ", name=" + getName() + ", age=" + getAge()
                + ", role=" + role + "}";
    }
}