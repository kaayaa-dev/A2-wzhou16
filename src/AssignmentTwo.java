// AssignmentTwo

import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collections;
import java.util.List;

/**
 * Demonstrates and verifies Parts 1 to 5 of the theme park simulation.
 */
public final class AssignmentTwo {
    // Prevents construction of the console entry point.
    private AssignmentTwo() {
    }

    /**
     * Runs the requested demonstration, or tests 1 to 5 in order when no argument is given.
     *
     * @param args optional command from 1 to 5, or 0 to exit
     */
    public static void main(String[] args) {
        if (args.length == 0) {
            // Part 1
            test1();
            // Part 2
            test2();
            // Part 3
            test3();
            // Part 4
            test4();
            // Part 5
            test5();
            return;
        }
        if (args.length != 1) {
            printUsage();
            return;
        }

        switch (args[0]) {
            case "0":
                System.out.println("Exiting the theme park simulation.");
                break;
            case "1":
                test1();
                break;
            case "2":
                test2();
                break;
            case "3":
                test3();
                break;
            case "4":
                test4();
                break;
            case "5":
                test5();
                break;
            default:
                printUsage();
                break;
        }
    }

    // Prints the supported command-line invocations.
    private static void printUsage() {
        System.out.println("Usage: java -cp out AssignmentTwo [0-5]");
        System.out.println("Omit the argument to run all tests. Use 0 to exit, or 1-5 to select a test.");
    }

    // Checks staff details and the age order of three visitors.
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

    // Checks attraction staffing and inspections through the shared contract.
    private static void test2() {
        System.out.println("\n=== test2 | Attractions and inspection ===");
        Staff employee = new Staff(201, "Jordan Lee", 29, "Operator and inspector");
        Ride ride = new Ride("R02", "River Rapids", 4);
        Show show = new Show("S02", "Sky Circus", 12);
        Toilet toilet = new Toilet("North Restroom");
        System.out.println("Created ride " + ride.getName() + ", show " + show.getName()
                + " and toilet " + toilet.getName() + ".");

        ride.assignOperator(employee);
        show.assignOperator(employee);
        check(ride.getOperator() == employee && show.getOperator() == employee, "Operators should be assigned.");
        ride.removeOperator();
        check(ride.getOperator() == null, "The ride operator should have been removed.");

        // One staff method can inspect either type through the Inspectable interface.
        check(employee.inspect(ride, true), "Staff should be able to inspect the ride.");
        check(employee.inspect(toilet, true), "Staff should be able to inspect the toilet.");
        check(ride.getLastInspectionResult().contains("staff 201") && !ride.isUnderInspection(),
                "The ride should record the outcome and reopen.");
        check(toilet.getLastInspectionResult().contains("staff 201") && toilet.tryUse(),
                "The toilet should record the outcome and be usable again.");

        check(toilet.beginInspection(), "The toilet should close when a new inspection starts.");
        check(!toilet.tryUse(), "The closed toilet should reject access.");
        toilet.finishInspection(employee, true);
        System.out.println("PASS test2");
    }

    // Checks FIFO removal, queue display and empty queue handling.
    private static void test3() {
        System.out.println("\n=== test3 | Waiting line ===");
        Ride ride = new Ride("R03", "Carousel", 3);
        Visitor a = new Visitor(31, "A", 18, "Day Pass");
        Visitor b = new Visitor(32, "B", 20, "Day Pass");
        Visitor c = new Visitor(33, "C", 22, "Day Pass");

        ride.enqueueVisitor(a);
        ride.enqueueVisitor(b);
        ride.enqueueVisitor(c);
        ride.printQueue();
        Visitor first = ride.dequeueVisitor();
        ride.printQueue();
        check(first == a && ride.getQueueSnapshot().equals(Arrays.asList(b, c)),
                "A should be first out, with B and C still waiting in order.");
        ride.dequeueVisitor();
        ride.dequeueVisitor();
        check(ride.dequeueVisitor() == null, "An empty queue should return no visitor.");
        System.out.println("PASS test3");
    }

    // Checks visitor identity lookup, total admissions and both history orders.
    private static void test4() {
        System.out.println("\n=== test4 | Visit history and sorting ===");
        Show show = new Show("S04", "Night Parade", 10);
        Visitor alexHighId = new Visitor(49, "Alex", 29, "Day Pass");
        Visitor mia = new Visitor(45, "Mia", 16, "Day Pass");
        Visitor alexLowId = new Visitor(42, "Alex", 34, "Annual Pass");
        show.recordVisit(alexHighId);
        show.recordVisit(mia);
        show.recordVisit(alexLowId);

        Visitor sameId = new Visitor(49, "A different profile", 40, "Evening Pass");
        check(show.hasServed(sameId), "An independent object with the same ID should match.");
        check(!show.hasServed(new Visitor(99, "Unknown", 28, "Day Pass")), "An unknown ID should not match.");
        List<Visitor> byAge = show.getHistoryByAge();
        List<Visitor> byName = show.getHistoryByNameThenId();
        show.printVisitCount();
        show.printHistory();
        show.printHistoryByAge();
        show.printHistoryByNameThenId();
        check(show.getVisitCount() == 3, "Three admissions should be recorded.");
        check(byAge.equals(Arrays.asList(mia, alexHighId, alexLowId)), "The age order is incorrect.");
        check(byName.equals(Arrays.asList(alexLowId, alexHighId, mia)), "The two Alex visitors should be in ID order.");
        check(show.getHistorySnapshot().equals(Arrays.asList(alexHighId, mia, alexLowId)),
                "Sorting should keep the original history order intact.");
        System.out.println("PASS test4");
    }

    // Checks shared batch processing and the different rules for rides and shows.
    private static void test5() {
        System.out.println("\n=== test5 | Operating a cycle ===");
        Staff employee = new Staff(501, "Sam Patel", 33, "Operator");
        Ride ride = new Ride("R05", "Forest Coaster", 2);
        Visitor a = new Visitor(51, "A", 18, "Day Pass");
        Visitor b = new Visitor(52, "B", 19, "Day Pass");
        Visitor c = new Visitor(53, "C", 20, "Day Pass");
        ride.enqueueVisitor(a);
        ride.enqueueVisitor(b);
        ride.enqueueVisitor(c);

        printState("Before the ride cycle", ride);
        check(ride.runCycle() == -1, "An unstaffed ride should refuse a cycle.");
        ride.assignOperator(employee);
        check(ride.runCycle() == 2, "The first ride cycle should serve two visitors.");
        printState("After the first ride cycle", ride);
        check(ride.getQueueSnapshot().equals(Arrays.asList(c)), "C should still be waiting.");
        check(ride.getHistorySnapshot().equals(Arrays.asList(a, b)), "The ride should have served A and B.");
        check(ride.getCycleCount() == 1, "The successful ride should have completed one cycle.");

        check(ride.beginInspection(), "The ride should close for inspection.");
        check(ride.runCycle() == -1, "A closed ride should refuse a cycle.");
        check(ride.getQueueSnapshot().equals(Arrays.asList(c)) && ride.getCycleCount() == 1,
                "Refusal should leave the queue and cycle count intact.");
        ride.finishInspection(employee, true);
        check(ride.runCycle() == 1, "The reopened ride should serve the remaining visitor.");
        check(ride.runCycle() == -1 && ride.getCycleCount() == 2, "An empty ride should refuse a cycle.");
        printState("After serving the last rider", ride);

        Show show = new Show("S05", "Open-Air Theatre", 5);
        show.assignOperator(employee);
        List<Visitor> showHistory = Arrays.asList(a, b);
        show.enqueueVisitor(a);
        show.enqueueVisitor(b);
        printState("Before the show with an audience", show);
        check(show.runCycle() == 2, "The show should serve both waiting visitors.");
        printState("After the show with an audience", show);
        check(show.getCycleCount() == 1 && show.getQueueSnapshot().isEmpty()
                && show.getHistorySnapshot().equals(showHistory),
                "The first show should clear the queue and record A and B in order.");

        printState("Before the empty show", show);
        check(show.runCycle() == 0, "A staffed show should run for an empty audience.");
        printState("After the empty show", show);
        check(show.getCycleCount() == 2 && show.getQueueSnapshot().isEmpty()
                && show.getVisitCount() == 2 && show.getHistorySnapshot().equals(showHistory),
                "The empty show should count as a cycle and keep A and B in the history.");
        show.removeOperator();
        check(show.runCycle() == -1 && show.getCycleCount() == 2 && show.getQueueSnapshot().isEmpty()
                && show.getHistorySnapshot().equals(showHistory),
                "The unstaffed show should refuse to run and keep its history and cycle count.");
        System.out.println("PASS test5");
    }

    // Show the queue, history and cycle count.
    private static void printState(String label, Attraction attraction) {
        System.out.println(label + " (" + attraction.getId() + "): cycles " + attraction.getCycleCount());
        attraction.printQueue();
        System.out.println("  History (" + attraction.getVisitCount() + "): " + attraction.getHistorySnapshot());
    }

    // Fails a demonstration immediately if an expected result is not observed.
    private static void check(boolean condition, String message) {
        if (!condition) {
            throw new IllegalStateException(message);
        }
    }
}