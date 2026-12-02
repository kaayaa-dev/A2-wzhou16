// AssignmentTwo.java
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collections;
import java.util.List;

public final class AssignmentTwo {
    public static void main(String[] args) {
        test1();
    }

    private static void test1() {
        System.out.println("\n=== test1 | Staff and visitors ===");
        Staff staff = new Staff(101, "Maya Chen", 34, "Operations supervisor");
        Visitor eldest = new Visitor(11, "Harper", 42, "Annual Pass");
        Visitor youngest = new Visitor(12, "Luca", 8, "Child Pass");
        Visitor middle = new Visitor(13, "Avery", 26, "Day Pass");
        List<Visitor> visitors = new ArrayList<>(Arrays.asList(eldest, youngest, middle));

        System.out.println("Employee: " + staff);
        System.out.println("Visitors before sorting: " + visitors);
        Collections.sort(visitors);
        System.out.println("Visitors by age: " + visitors);
        check(visitors.equals(Arrays.asList(youngest, middle, eldest)), "Visitor ages should be in ascending order.");

        System.out.println("Attempt to set a negative age.");
        try {
            youngest.setAge(-1);
            throw new IllegalStateException("A negative age should be rejected.");
        } catch (IllegalArgumentException e) {
            System.out.println("Age rejected: " + e.getMessage() + " Current age: " + youngest.getAge());
        }
        check(youngest.getAge() == 8, "An invalid update should leave the current age intact.");
        System.out.println("PASS test1");
    }

    private static void check(boolean condition, String message) {
        if (!condition) {
            throw new IllegalStateException(message);
        }
    }
}