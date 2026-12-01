// Person

/**
 * Holds the validated details shared by park staff and visitors.
 */
public abstract class Person {
    private final int id;
    private String name;
    private int age;

    /**
     * Creates a person with an identifier, name and age.
     *
     * @param id the positive identifier
     * @param name the nonblank name
     * @param age the nonnegative age in years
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
    public final String getName() {
        return name;
    }

    /**
     * Changes the person's name.
     *
     * @param name the new name, which must contain text
     */
    public final void setName(String name) {
        this.name = requireText(name, "Name");
        System.out.println("Person " + id + " changed name to " + this.name + ".");
    }

    /**
     * Gets this person's age in years.
     *
     * @return the nonnegative age
     */
    public final int getAge() {
        return age;
    }

    /**
     * Changes the person's age.
     *
     * @param age the new age in years, which must be nonnegative
     */
    public final void setAge(int age) {
        this.age = requireAge(age);
        System.out.println("Person " + id + " changed age to " + this.age + ".");
    }

    // Checks a required text field before a model object stores it.
    static String requireText(String value, String field) {
        if (value == null || value.trim().length() == 0) {
            throw new IllegalArgumentException(field + " must not be blank.");
        }
        return value;
    }

    // Checks an age before construction or assignment.
    private static int requireAge(int age) {
        if (age < 0) {
            throw new IllegalArgumentException("Age must be nonnegative.");
        }
        return age;
    }
}