// AssignmentTwo

import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collections;
import java.util.List;
import java.util.Map;

/**
 * Demonstrates and verifies Parts 1 through 6 of the theme park simulation.
 */
public final class AssignmentTwo {
    private AssignmentTwo() {
    }

    public static void main(String[] args) {
        test1();
        test2();
        test3();
        test4();
        test5();
        test6();
    }

    // Checks staff and visitor profiles, the natural order and validated updates.
    private static void test1() {
        System.out.println("[CHECK] Part 1 | Staff and visitors");
        Staff operator = new Staff(101, "Maya Chen", 34, "Operator");
        Staff inspector = new Staff(102, "Jordan Lee", 29, "Inspector");
        Visitor eldest = new Visitor(11, "Harper", 42, "Annual Pass", 175, false);
        Visitor youngest = new Visitor(12, "Luca", 5, "Child Pass", 105, true);
        Visitor middle = new Visitor(13, "Avery", 26, "Day Pass", 164, false);
        Visitor teen = new Visitor(14, "Ari", 14, "Day Pass", 150, false);
        List<Visitor> visitors = new ArrayList<>(Arrays.asList(eldest, youngest, middle, teen));

        System.out.println("[CREATE] " + operator);
        System.out.println("[CREATE] " + inspector);
        for (Visitor visitor : visitors) {
            System.out.println("[CREATE] " + visitor);
        }
        Collections.sort(visitors);
        System.out.println("[CHECK] Visitors by age:");
        for (Visitor visitor : visitors) {
            System.out.println("[CHECK] " + visitor.getName() + ", age " + visitor.getAge());
        }
        check(visitors.equals(Arrays.asList(youngest, teen, middle, eldest)), "Visitor ages should be in order.");

        youngest.setTicketType("Family Pass");
        check("Family Pass".equals(youngest.getTicketType()), "A valid ticket update should succeed.");
        expectRejected(IllegalArgumentException.class, "Visitor 12 set age to -1", () -> youngest.setAge(-1));
        expectRejected(IllegalArgumentException.class, "Visitor 12 set age to 121", () -> youngest.setAge(121));
        expectRejected(IllegalArgumentException.class, "Visitor 12 set height to 0 cm", () -> youngest.setHeightCm(0));
        expectRejected(IllegalArgumentException.class, "Visitor 12 set height to 301 cm", () -> youngest.setHeightCm(301));
        requireRejection(IllegalArgumentException.class, "Create staff 103 with age 121",
                () -> new Staff(103, "Pat", 121, "Operator"));
        requireRejection(IllegalArgumentException.class, "Create visitor 15 with height 0 cm",
                () -> new Visitor(15, "Jo", 5, "Child Pass", 0, false));
        check(youngest.getAge() == 5 && youngest.getHeightCm() == 105, "Invalid updates should keep the old values.");
        System.out.println("[CHECK] Visitor 12 kept age " + youngest.getAge() + " and height "
                + youngest.getHeightCm() + " cm after rejected updates.");
        System.out.println("[RESULT] Part 1 PASS");
    }

    // Checks both inspection outcomes on facilities sharing the same interface.
    private static void test2() {
        System.out.println("[CHECK] Part 2 | Attractions and inspection");
        Staff operator = new Staff(201, "Sam Patel", 33, "Operator");
        Staff inspector = new Staff(202, "Jordan Lee", 29, "Inspector");
        Ride ride = new Ride("R02", "River Rapids", 4);
        Show show = new Show("S02", "Sky Circus", 12);
        Toilet toilet = new Toilet("North Restroom");

        ride.assignOperator(operator);
        show.assignOperator(operator);
        check(ride.getOperator() == operator && show.getOperator() == operator, "Both operators should be assigned.");
        ride.removeOperator();
        check(ride.getOperator() == null, "The ride operator should have been removed.");
        ride.assignOperator(operator);
        ride.enqueueVisitor(new Visitor(21, "Lee", 20, "Day Pass", 165, false));

        check(inspector.inspect(ride, false), "A failed outcome can complete an inspection.");
        verifyFailedInspection(ride);
        verifyRideRefused(ride);
        check(inspector.inspect(ride, true), "The ride should complete reinspection.");
        verifyPassedInspection(ride);
        check(ride.runCycle() == 1, "The reopened ride should serve the waiting visitor.");

        check(inspector.inspect(toilet, false), "The same method should complete the toilet inspection.");
        verifyFailedInspection(toilet);
        check(!toilet.tryUse(), "The failed toilet should remain closed.");
        check(toilet.beginInspection() && !toilet.tryUse(), "The toilet should also close during reinspection.");
        toilet.finishInspection(inspector, true);
        verifyPassedInspection(toilet);
        check(toilet.tryUse(), "The reinspected toilet should reopen.");
        System.out.println("[RESULT] Part 2 PASS");
    }

    private static void verifyFailedInspection(Inspectable target) {
        check(!target.isUnderInspection() && target.isSuspended()
                && target.getLastInspectionResult().startsWith("FAIL"), "A failed inspection should end and suspend the facility.");
    }

    private static void verifyPassedInspection(Inspectable target) {
        check(!target.isUnderInspection() && !target.isSuspended()
                && target.getLastInspectionResult().startsWith("PASS"), "A passed inspection should reopen the facility.");
    }

    // Checks FIFO, cancellation by confirmation and transfer after validating both queues.
    private static void test3() {
        System.out.println("[CHECK] Part 3 | Waiting line, cancellation and transfer");
        Park park = new Park();
        Ride ride = new Ride("R03", "Carousel", 3);
        Ride strict = new Ride("R03X", "Ridge Drop", 2, 25, 60, 160);
        Show show = new Show("S03", "Garden Theatre", 5);
        Visitor a = new Visitor(31, "A", 18, "Day Pass", 155, false);
        Visitor b = new Visitor(32, "B", 20, "Day Pass", 160, false);
        Visitor c = new Visitor(33, "C", 22, "Day Pass", 165, false);
        Visitor d = new Visitor(34, "D", 24, "Day Pass", 170, false);
        Visitor e = new Visitor(35, "E", 26, "Day Pass", 175, false);
        registerVisitors(park, a, b, c, d, e);
        check(park.registerAttraction(ride) && park.registerAttraction(strict) && park.registerAttraction(show),
                "The queue destinations should be registered.");

        check(park.enqueueVisitor("R03", 31) && park.enqueueVisitor("R03", 32)
                && park.enqueueVisitor("R03", 33) && park.enqueueVisitor("R03", 34), "A through D should join R03.");
        ride.printQueue();
        Visitor first = ride.dequeueVisitor();
        ride.printQueue();
        List<Visitor> originalQueue = Arrays.asList(b, c, d);
        check(first == a && ride.getQueueSnapshot().equals(originalQueue), "Taking A should leave B, C and D.");
        check(park.enqueueVisitor("S03", 31) && park.enqueueVisitor("S03", 35), "A and E should join S03.");
        show.printQueue();

        check(!show.cancelQueueByVisitorId(a.getId(), false) && show.getQueueSnapshot().equals(Arrays.asList(a, e)),
                "Declining cancellation should keep A at the front.");
        check(!park.transferVisitor("R03", "S03", 33, false), "The declined transfer should fail.");
        check(ride.getQueueSnapshot().equals(originalQueue) && show.getQueueSnapshot().equals(Arrays.asList(a, e)),
                "Declining a transfer should keep both queues in order.");
        check(!park.transferVisitor("R03", "R03X", 33, true), "The strict ride should reject C's transfer.");
        check(ride.getQueueSnapshot().equals(originalQueue) && strict.getQueueSnapshot().isEmpty(),
                "Ineligibility should keep both queues unchanged.");
        check(park.transferVisitor("R03", "S03", 33, true), "The confirmed transfer should succeed.");
        ride.printQueue();
        show.printQueue();
        check(ride.getQueueSnapshot().equals(Arrays.asList(b, d))
                && show.getQueueSnapshot().equals(Arrays.asList(a, e, c)), "C should move to the tail behind A and E.");
        check(!park.unregisterVisitor(c.getId()), "C is still waiting in S03 after transfer.");

        check(park.cancelQueue("S03", e.getId(), true), "The confirmed cancellation should remove E.");
        show.printQueue();
        check(show.getQueueSnapshot().equals(Arrays.asList(a, c)) && park.findVisitor(e.getId()) == e,
                "Cancellation should keep the other visitors in order and E registered.");

        Ride emptyRide = new Ride("R03B", "Mini Train", 3);
        check(emptyRide.dequeueVisitor() == null, "An empty queue should return no visitor.");
        System.out.println("[RESULT] Part 3 PASS");
    }

    // Checks visitor identity lookup, total admissions and both history orders.
    private static void test4() {
        System.out.println("[CHECK] Part 4 | Visit history and sorting");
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
        System.out.println("[RESULT] Part 4 PASS");
    }

    // Checks qualification, cycle processing, refusals and an empty show.
    private static void test5() {
        System.out.println("[CHECK] Part 5 | Eligibility and operating a cycle");
        Staff operator = new Staff(501, "Sam Patel", 33, "Operator");
        Staff inspector = new Staff(502, "Drew Lin", 38, "Inspector");
        Ride ride = new Ride("R05", "Family Coaster", 2, 3, 80, 95);
        Ride strict = new Ride("R05X", "Forest Drop", 2, 12, 65, 140);
        Visitor a = new Visitor(51, "A", 5, "Child Pass", 105, true);
        Visitor b = new Visitor(52, "B", 19, "Day Pass", 150, false);
        Visitor c = new Visitor(53, "C", 20, "Day Pass", 165, false);

        check(ride.enqueueVisitor(a), "The family ride should accept A and log the health declaration.");
        check(!strict.enqueueVisitor(a) && strict.getQueueSnapshot().isEmpty() && strict.getVisitCount() == 0
                && strict.getCycleCount() == 0, "The stricter ride should refuse the same child without changing state.");
        check(ride.enqueueVisitor(b) && ride.enqueueVisitor(c), "B and C should join the family ride.");
        verifyRideRefused(ride);
        ride.assignOperator(operator);
        ride.printState("Before the ride cycle");
        check(ride.runCycle() == 2, "The first ride cycle should serve two visitors.");
        ride.printState("After the ride cycle");
        check(ride.getQueueSnapshot().equals(Arrays.asList(c)) && ride.getHistorySnapshot().equals(Arrays.asList(a, b))
                && ride.getCycleCount() == 1, "The ride should serve A and B and leave C waiting.");

        check(ride.beginInspection(), "The ride should close for inspection.");
        verifyRideRefused(ride);
        ride.finishInspection(inspector, false);
        verifyFailedInspection(ride);
        verifyRideRefused(ride);
        check(inspector.inspect(ride, true), "Reinspection should complete.");
        check(ride.runCycle() == 1, "The reopened ride should serve the remaining visitor.");
        verifyRideRefused(ride);

        Show show = new Show("S05", "Open-Air Theatre", 5);
        show.assignOperator(operator);
        List<Visitor> showHistory = Arrays.asList(a, b);
        show.enqueueVisitor(a);
        show.enqueueVisitor(b);
        show.printState("Before the show");
        check(show.runCycle() == 2, "The show should serve both visitors.");
        show.printState("After the show");
        check(show.getCycleCount() == 1 && show.getQueueSnapshot().isEmpty()
                && show.getHistorySnapshot().equals(showHistory), "The first show should serve A and B in order.");
        check(show.runCycle() == 0 && show.getCycleCount() == 2 && show.getQueueSnapshot().isEmpty()
                && show.getHistorySnapshot().equals(showHistory), "The empty show should add one cycle and no visits.");
        show.removeOperator();
        check(show.runCycle() == -1 && show.getCycleCount() == 2, "An unstaffed show should refuse to run.");
        System.out.println("[RESULT] Part 5 PASS");
    }

    private static void verifyRideRefused(Ride ride) {
        List<Visitor> queue = ride.getQueueSnapshot();
        List<Visitor> history = ride.getHistorySnapshot();
        int cycles = ride.getCycleCount();
        check(ride.runCycle() == -1 && ride.getCycleCount() == cycles
                && ride.getQueueSnapshot().equals(queue) && ride.getHistorySnapshot().equals(history),
                "A refused ride cycle should keep its queue, history and cycle count.");
    }

    // Checks active lookup and historical statistics after a visitor deregisters.
    private static void test6() {
        System.out.println("[CHECK] Part 6 | Park registration and attendance");
        Park park = new Park();
        Ride ride = new Ride("R06", "Bumper Cars", 1);
        Show show = new Show("S06", "Puppet Theatre", 6);
        Staff rideOperator = new Staff(601, "Robin Hill", 32, "Ride operator");
        Staff showOperator = new Staff(602, "Finley Green", 30, "Show operator");
        Visitor visitor = new Visitor(42, "Charlie", 27, "Day Pass", 168, false);
        int visitorId = visitor.getId();

        registerVisitors(park, visitor);
        check(park.findVisitor(visitorId) == visitor, "The active lookup should return the canonical visitor.");
        check(park.registerAttraction(ride) && park.registerAttraction(show), "Both attractions should be registered.");
        check(park.findAttraction("R06") == ride && park.findAttraction("S06") == show,
                "Both registered attractions should be found by ID.");
        System.out.println("[CHECK] Found visitor " + visitorId + " and attractions R06 and S06 by ID.");
        ride.assignOperator(rideOperator);
        show.assignOperator(showOperator);

        check(park.enqueueVisitor("R06", visitorId), "The registered visitor should join the ride.");
        Visitor sameId = new Visitor(visitorId, "Charlie", 27, "Day Pass", 168, false);
        check(!ride.enqueueVisitor(sameId) && ride.getQueueSnapshot().equals(List.of(visitor)),
                "The same ID cannot claim a second queue spot.");
        check(!park.unregisterVisitor(visitorId), "The visitor cannot deregister while in a queue.");
        check(ride.runCycle() == 1 && ride.getQueueSnapshot().isEmpty()
                && ride.getHistorySnapshot().equals(List.of(visitor)), "The first cycle should serve the visitor once.");
        check(ride.enqueueVisitor(sameId) && ride.getQueueSnapshot().get(0) == visitor,
                "Direct enqueue should use the registered object for the supplied ID.");
        check(ride.runCycle() == 1 && ride.getHistorySnapshot().equals(List.of(visitor, visitor))
                && park.countDistinctVisitors() == 1, "A repeat ride should record two visits by one visitor.");
        System.out.println("[CHECK] Visitor " + visitorId + " rode R06 twice. Ride visits " + ride.getVisitCount()
                + ", distinct visitors " + park.countDistinctVisitors() + ".");
        check(park.enqueueVisitor("S06", visitorId) && show.runCycle() == 1, "The same visitor should attend the show.");

        List<Visitor> rideHistory = ride.getHistorySnapshot();
        List<Visitor> showHistory = show.getHistorySnapshot();
        check(park.updateVisitorTicket(visitorId, "Annual Pass") && rideHistory.get(0) == visitor
                && "Annual Pass".equals(rideHistory.get(0).getTicketType()),
                "Changing the canonical ticket should be visible through historical references.");
        check(park.unregisterVisitor(visitorId) && park.findVisitor(visitorId) == null, "The visitor should become inactive.");
        check(!show.enqueueVisitor(visitor), "Direct enqueue must refuse a deregistered visitor.");
        Map<String, Integer> counts = park.getServiceCounts();
        int distinct = park.countDistinctVisitors();
        check(counts.equals(Map.of("R06", 2, "S06", 1)) && park.getTotalAdmissions() == 3 && distinct == 1
                && ride.getHistorySnapshot().equals(rideHistory) && show.getHistorySnapshot().equals(showHistory),
                "Deregistration should keep history and statistics.");
        System.out.println("[CHECK] After deregistration: Ride " + counts.get("R06") + " + Show " + counts.get("S06")
                + " = park total " + park.getTotalAdmissions() + ", distinct visitors " + distinct + ".");
        verifyLockedMeasurements(visitor);
        check(park.reregisterVisitor(visitorId) && park.findVisitor(visitorId) == visitor,
                "Re-registration should reactivate the original profile.");
        verifyLockedMeasurements(visitor);
        System.out.println("[CHECK] Visitor " + visitorId + " kept locked age and height after deregistration and re-registration.");
        System.out.println("[RESULT] Part 6 PASS");
    }

    private static void registerVisitors(Park park, Visitor... visitors) {
        for (Visitor visitor : visitors) {
            check(park.registerVisitor(visitor), "Could not register visitor " + visitor.getId() + ".");
        }
    }

    private static void verifyLockedMeasurements(Visitor visitor) {
        int age = visitor.getAge();
        int height = visitor.getHeightCm();
        requireRejection(IllegalStateException.class, "Visitor " + visitor.getId() + " change age",
                () -> visitor.setAge(age + 1));
        requireRejection(IllegalStateException.class, "Visitor " + visitor.getId() + " change height",
                () -> visitor.setHeightCm(height + 1));
        check(age == visitor.getAge() && height == visitor.getHeightCm(), "Locked measurements should stay the same.");
    }

    private static void expectRejected(Class<? extends RuntimeException> expected, String operation, Runnable action) {
        System.out.println("[REFUSED] " + operation + ": " + requireRejection(expected, operation, action));
    }

    private static String requireRejection(Class<? extends RuntimeException> expected, String operation, Runnable action) {
        try {
            action.run();
        } catch (RuntimeException e) {
            if (!expected.isInstance(e)) {
                throw e;
            }
            return e.getMessage();
        }
        throw new IllegalStateException(operation + " should have been rejected.");
    }

    // Fails a demonstration immediately if an expected result is not observed.
    private static void check(boolean condition, String message) {
        if (!condition) {
            throw new IllegalStateException(message);
        }
    }
}