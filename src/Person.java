// Person

/**
 * Holds the validated details shared by park staff and visitors.
 */
public abstract class Person {
    static final int MAX_AGE = 120;
    private final int id;
    private String name;
    private int age;

    /**
     * Creates a person with an identifier, name and age.
     *
     * @param id the positive identifier
     * @param name the nonblank name
     * @param age the age in years, from 0 through 120
     * @throws IllegalArgumentException if the ID, name or age is invalid
     */
    protected Person(int id, String name, int age) {
        if (id <= 0) {
            throw new IllegalArgumentException("Person ID must be positive.");
        }
        this.id = id;
        this.name = requireText(name, "Name");
        this.age = requireAge(age);
    }

    /**
     * Gets this person's permanent identifier.
     *
     * @return the positive numeric ID
     */
    public final int getId() {
        return id;
    }

    /**
     * Gets this person's current name.
     *
     * @return the person's name
     */
    public final synchronized String getName() {
        return name;
    }

    /**
     * Changes the person's name.
     *
     * @param name the new name, which must contain text
     */
    public final synchronized void setName(String name) {
        String previous = this.name;
        this.name = requireText(name, "Name");
        System.out.println("[UPDATE] Person " + id + " name: " + previous + " -> " + this.name + ".");
    }

    /**
     * Gets this person's age in years.
     *
     * @return the age in years, from 0 through 120
     */
    public final synchronized int getAge() {
        return age;
    }

    /**
     * Changes this person's age.
     *
     * @param age the new age in years, from 0 through 120
     * @throws IllegalStateException if this person's age has been locked
     */
    public final synchronized void setAge(int age) {
        int validatedAge = requireAge(age);
        checkMeasurementChangeAllowed();
        int previous = this.age;
        this.age = validatedAge;
        System.out.println("[UPDATE] Person " + id + " age: " + previous + " -> " + this.age + ".");
    }

    // Visitors lock both of their measurements on first registration.
    void checkMeasurementChangeAllowed() {
    }

    // Checks a required text field before a model object stores it.
    static String requireText(String value, String field) {
        if (value == null || value.isBlank()) {
            throw new IllegalArgumentException(field + " must not be blank.");
        }
        return value;
    }

    // Checks an age before construction or assignment.
    static int requireAge(int age) {
        if (age < 0 || age > MAX_AGE) {
            throw new IllegalArgumentException("Age must be between 0 and " + MAX_AGE + ".");
        }
        return age;
    }
}