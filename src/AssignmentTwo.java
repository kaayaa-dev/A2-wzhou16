// AssignmentTwo.java

import java.io.BufferedReader;
import java.io.BufferedWriter;
import java.io.File;
import java.io.FileReader;
import java.io.FileWriter;
import java.io.IOException;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collections;
import java.util.List;
import java.util.Map;
import java.util.NoSuchElementException;
import java.util.Scanner;
import java.util.concurrent.TimeUnit;

/**
 * Demonstrates and verifies all eight parts of the theme park simulation.
 */
public final class AssignmentTwo {
    private static final Runnable[] DEMONSTRATIONS = {
        () -> test1(), // Part 1: Staff and visitor profiles
        () -> test2(), // Part 2: Inspection and reinspection
        () -> test3(), // Part 3: Waiting lines, cancellation and transfer
        () -> test4(), // Part 4: Visit history and sorting
        () -> test5(), // Part 5: Eligibility and operating cycles
        () -> test6(), // Part 6: Registration and park attendance
        () -> test7(), // Part 7: Backup and restore
        () -> test8()  // Part 8: Concurrent operation
    };

    // Prevents construction of the console entry point.
    private AssignmentTwo() {
    }

    /**
     * Runs all eight demonstrations before opening the interactive console.
     * A numeric argument runs only the selected demonstration.
     *
     * @param args optional demonstration number from 1 to 8, or 0 to exit
     */
    public static void main(String[] args) {
        if (args.length != 0) {
            runDirect(args);
            return;
        }
        for (int i = 0; i < DEMONSTRATIONS.length; i++) {
            if (i > 0) {
                System.out.println();
            }
            DEMONSTRATIONS[i].run();
        }
        System.out.println();
        System.out.println("[CHECK] All eight demonstrations finished. Opening the interactive console.");
        try (Scanner input = new Scanner(System.in)) {
            new ParkConsole(input).open();
            System.out.println("[CHECK] Exiting the theme park simulation.");
        } catch (NoSuchElementException e) {
            System.out.println("[CHECK] Input closed. Exiting the theme park simulation.");
        }
    }

    private static void runDirect(String[] args) {
        if (args.length == 1 && args[0].length() == 1
                && args[0].charAt(0) >= '0' && args[0].charAt(0) <= '8') {
            int part = Integer.parseInt(args[0]);
            if (part == 0) {
                System.out.println("[CHECK] Exiting the theme park simulation.");
            } else {
                DEMONSTRATIONS[part - 1].run();
            }
        } else {
            System.out.println("[REFUSED] Use java -cp out AssignmentTwo [1-8]."
                    + " Omit the argument to run all eight demonstrations and open the interactive console.");
        }
    }

    private static void printPartHeading(int part, String title) {
        System.out.println("=== Part " + part + " | " + title + " ===");
    }

    // Checks staff and visitor profiles, the natural order and validated updates.
    private static void test1() {
        printPartHeading(1, "Staff and visitors");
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
        expectIllegalArgument("Visitor 12 set age to -1", true, () -> youngest.setAge(-1));
        expectIllegalArgument("Visitor 12 set age to 121", true, () -> youngest.setAge(121));
        expectIllegalArgument("Visitor 12 set height to 0 cm", true, () -> youngest.setHeightCm(0));
        expectIllegalArgument("Visitor 12 set height to 301 cm", true, () -> youngest.setHeightCm(301));
        expectIllegalArgument("Create staff 103 with age 121", false,
                () -> new Staff(103, "Pat", 121, "Operator"));
        expectIllegalArgument("Create visitor 15 with height 0 cm", false,
                () -> new Visitor(15, "Jo", 5, "Child Pass", 0, false));
        check(youngest.getAge() == 5 && youngest.getHeightCm() == 105, "Invalid updates should keep the old values.");
        System.out.println("[CHECK] Visitor 12 kept age " + youngest.getAge() + " and height "
                + youngest.getHeightCm() + " cm after rejected updates.");
        System.out.println("[RESULT] Part 1 PASS");
    }

    // Checks both inspection outcomes on facilities sharing the same interface.
    private static void test2() {
        printPartHeading(2, "Attractions and inspection");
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

        check(ride.beginInspection(), "The ride should close when inspection begins.");
        boolean underInspection = ride.isUnderInspection();
        System.out.println("[CHECK] " + ride.getId() + " isUnderInspection(): " + underInspection + ".");
        check(underInspection, "The ride should report that inspection is in progress.");
        verifyRideRefused(ride);
        ride.finishInspection(inspector, false);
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
        printPartHeading(3, "Waiting line, cancellation and transfer");
        Park park = new Park();
        Ride ride = new Ride("R03", "Carousel", 3);
        Ride strict = new Ride("R03X", "Ridge Drop", 2, 25, 60, 160);
        Show show = new Show("S03", "Garden Theatre", 5);
        Visitor a = new Visitor(31, "A", 18, "Day Pass", 155, false);
        Visitor b = new Visitor(32, "B", 20, "Day Pass", 160, false);
        Visitor c = new Visitor(33, "C", 22, "Day Pass", 165, false);
        Visitor d = new Visitor(34, "D", 24, "Day Pass", 170, false);
        Visitor e = new Visitor(35, "E", 26, "Day Pass", 175, false);
        registerVisitors(park, new Visitor[]{a, b, c, d, e});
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
        printPartHeading(4, "Visit history and sorting");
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
        printPartHeading(5, "Eligibility and operating a cycle");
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
        printPartHeading(6, "Park registration and attendance");
        Park park = new Park();
        Ride ride = new Ride("R06", "Bumper Cars", 1);
        Show show = new Show("S06", "Puppet Theatre", 6);
        Staff rideOperator = new Staff(601, "Robin Hill", 32, "Ride operator");
        Staff showOperator = new Staff(602, "Finley Green", 30, "Show operator");
        Visitor visitor = new Visitor(42, "Charlie", 27, "Day Pass", 168, false);
        int visitorId = visitor.getId();

        registerVisitors(park, new Visitor[]{visitor});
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

    // Checks a normal backup, a missing file, a damaged queue and damaged history.
    private static void test7() {
        printPartHeading(7, "Backup and restore");
        try {
            testBackupFiles();
        } catch (IOException e) {
            throw new IllegalStateException("test7 could not prepare its sample files: " + e.getMessage(), e);
        }
        System.out.println("[RESULT] Part 7 PASS");
    }

    private static void testBackupFiles() throws IOException {
        Park original = new Park();
        Ride ride = new Ride("R07", "Tidal Wave", 2, 12, 65, 135);
        Show show = new Show("S07", "Firefly Stage", 1);
        Staff rideOperator = new Staff(701, "Aria Wong", 37, "Ride operator");
        Staff showOperator = new Staff(702, "River Jones", 41, "Show operator");
        Staff inspector = new Staff(703, "Rachel Wu", 36, "Inspector");
        Visitor a = new Visitor(71, "Emi", 18, "Day Pass", 150, false);
        Visitor b = new Visitor(72, "Francis", 32, "Annual Pass", 180, false);
        Visitor c = new Visitor(73, "Jess\\Lee", 27, "Evening Pass", 168, true);
        Visitor d = new Visitor(74, "Taylor", 20, "Day Pass", 157, false);
        Visitor idle = new Visitor(75, "Kit", 5, "Child Pass", 105, false);

        registerVisitors(original, new Visitor[]{a, b, c, d, idle});
        check(original.registerAttraction(ride) && original.registerAttraction(show), "R07 and S07 should be registered.");
        ride.assignOperator(rideOperator);
        show.assignOperator(showOperator);
        check(ride.enqueueVisitor(b) && ride.enqueueVisitor(a) && ride.enqueueVisitor(d) && ride.enqueueVisitor(c),
                "The backup ride should queue B, A, D and C.");
        check(show.enqueueVisitor(c) && show.enqueueVisitor(b) && show.enqueueVisitor(d),
                "The backup show should queue C, B and D.");
        check(ride.runCycle() == 2 && show.runCycle() == 1, "Both attractions should have visits and a queue.");
        check(original.unregisterVisitor(a.getId()), "Visitor 71 should deregister after riding.");
        check(inspector.inspect(ride, false), "A failed ride inspection should complete before saving.");
        verifyFailedInspection(ride);

        File directory = createTestBackupDirectory();
        File normal = new File(directory, "normal.txt");
        File missing = new File(directory, "missing.txt");
        File brokenQueue = new File(directory, "bad-queue.txt");
        File brokenHistory = new File(directory, "bad-history.txt");
        try {
            check(ParkIO.save(original, normal), "The normal backup should be saved.");
            Park restored = ParkIO.load(normal);
            check(restored != null && restored != original, "The loader should return a fresh park.");
            Ride restoredRide = verifyBackup(original, restored, ride, show);
            Visitor restoredIdle = restored.findVisitor(idle.getId());
            Map<Integer, Visitor> restoredProfiles = restored.getVisitorProfiles();
            check(restoredIdle != null && restoredIdle == restoredProfiles.get(idle.getId()),
                    "The active lookup should return the profile for the visitor who never queued.");
            check(restored.findVisitor(a.getId()) == null, "A history-only visitor must remain deregistered.");
            Visitor restoredArchive = restoredProfiles.get(a.getId());
            check(restoredRide.getHistorySnapshot().get(1) == restoredArchive, "History should use the archived object.");
            verifyLockedMeasurements(restoredArchive);
            verifyLockedMeasurements(restoredIdle);
            System.out.println("[CHECK] Normal backup verified: 2 attractions, "
                    + restored.getRegisteredVisitorIds().size() + " active visitors, "
                    + restored.getTotalAdmissions() + " admissions, and R07 still suspended.");
            for (Attraction attraction : restored.getAttractions()) {
                System.out.println("[CHECK] " + attraction.getId() + " restored operator ID: "
                        + attraction.getOperator().getId() + ".");
                attraction.printState("Restored state");
            }

            verifyFailedInspection(restoredRide);
            verifyRideRefused(restoredRide);
            check(inspector.inspect(restoredRide, true), "The restored ride should complete reinspection.");
            verifyPassedInspection(restoredRide);
            check(restoredRide.runCycle() == 2 && restoredRide.getCycleCount() == 2
                    && restoredRide.getQueueSnapshot().isEmpty()
                    && restoredRide.getHistorySnapshot().equals(Arrays.asList(b, a, d, c)),
                    "The restored ride should append its next visits in queue order.");
            check(restored.getTotalAdmissions() == 5 && original.getTotalAdmissions() == 3
                    && ride.getQueueSnapshot().equals(Arrays.asList(d, c)) && ride.isSuspended(),
                    "Running a restored copy should update only its own progress.");

            System.out.println("[TEST] Load a missing backup and expect a file-not-found error.");
            check(ParkIO.load(missing) == null, "The missing file should fail gracefully.");

            List<String> normalRows = new ArrayList<>();
            try (BufferedReader reader = new BufferedReader(new FileReader(normal))) {
                String line;
                while ((line = reader.readLine()) != null) {
                    normalRows.add(line);
                }
            }
            List<String> badQueueRows = new ArrayList<>(normalRows);
            replaceTestRow(badQueueRows, "QUEUE\tR07\t", "QUEUE\tR07\t999,74,abc,73");
            writeTestRows(brokenQueue, badQueueRows);
            System.out.println("[TEST] Load a damaged queue and expect invalid queue entries to be skipped.");
            Park recovered = ParkIO.load(brokenQueue);
            check(recovered != null, "The park should load after skipping the two invalid queue entries.");
            List<Visitor> recoveredQueue = verifyBackup(original, recovered, ride, show).getQueueSnapshot();
            System.out.println("[CHECK] R07 queue restored to " + recoveredQueue.get(0).getId() + ","
                    + recoveredQueue.get(1).getId() + ". R07 history, S07 and park total of "
                    + recovered.getTotalAdmissions() + " verified.");

            List<String> badHistoryRows = new ArrayList<>(normalRows);
            replaceTestRow(badHistoryRows, "HISTORY\tR07\t", "HISTORY\tR07\t72,999");
            writeTestRows(brokenHistory, badHistoryRows);
            System.out.println("[TEST] Load a damaged history and expect the invalid reference to prevent restore.");
            check(ParkIO.load(brokenHistory) == null, "An unknown history ID must reject the backup.");
        } finally {
            deleteTestFile(brokenHistory);
            deleteTestFile(brokenQueue);
            deleteTestFile(normal);
            deleteTestFile(directory);
        }
    }

    private static Ride verifyBackup(Park original, Park restored, Ride ride, Show show) {
        check(restored.getAttractions().size() == original.getAttractions().size()
                && restored.getTotalAdmissions() == 3, "The original attractions and three admissions should be restored.");
        check(restored.getRegisteredVisitorIds().equals(original.getRegisteredVisitorIds()), "Registered IDs differ.");
        Map<Integer, Visitor> expectedProfiles = original.getVisitorProfiles();
        Map<Integer, Visitor> restoredProfiles = restored.getVisitorProfiles();
        check(restoredProfiles.keySet().equals(expectedProfiles.keySet()), "The archived visitor IDs differ.");
        for (Visitor visitor : expectedProfiles.values()) {
            verifyVisitor(visitor, restoredProfiles.get(visitor.getId()), "archived visitor " + visitor.getId());
        }
        Attraction restoredRide = restored.findAttraction("R07");
        Attraction restoredShow = restored.findAttraction("S07");
        verifyRestoredAttraction(ride, restoredRide);
        verifyRestoredAttraction(show, restoredShow);
        for (Attraction attraction : Arrays.asList(restoredRide, restoredShow)) {
            for (Visitor visitor : attraction.getQueueSnapshot()) {
                check(visitor == restoredProfiles.get(visitor.getId()), "The queue must use the canonical profile.");
            }
            for (Visitor visitor : attraction.getHistorySnapshot()) {
                check(visitor == restoredProfiles.get(visitor.getId()), "The history must use the canonical profile.");
            }
        }
        return (Ride) restoredRide;
    }

    // Make a new folder for this test's files.
    private static File createTestBackupDirectory() throws IOException {
        File directory = new File("a2-park-test");
        int suffix = 1;
        while (!directory.mkdir()) {
            if (!directory.exists()) {
                throw new IOException("Could not create test directory " + directory + ".");
            }
            directory = new File("a2-park-test-" + suffix);
            suffix++;
        }
        return directory;
    }

    private static void replaceTestRow(List<String> rows, String prefix, String replacement) {
        for (int i = 0; i < rows.size(); i++) {
            if (rows.get(i).startsWith(prefix)) {
                rows.set(i, replacement);
                return;
            }
        }
        throw new IllegalStateException("Missing test record beginning with " + prefix);
    }

    // Write the sample rows one line at a time.
    private static void writeTestRows(File file, List<String> rows) throws IOException {
        try (BufferedWriter writer = new BufferedWriter(new FileWriter(file))) {
            for (String row : rows) {
                writer.write(row);
                writer.newLine();
            }
        }
    }

    // Remove a test file if it was created.
    private static void deleteTestFile(File file) {
        try {
            if (file.exists() && !file.delete()) {
                System.out.println("[REFUSED] Could not clean up test file " + file + ".");
            }
        } catch (RuntimeException e) {
            System.out.println("[REFUSED] Could not clean up test file " + file + ": " + e.getMessage());
        }
    }

    // Checks all fields and visitor details for one restored attraction.
    private static void verifyRestoredAttraction(Attraction expected, Attraction restored) {
        check(restored != null && restored != expected, "Load should recreate attraction " + expected.getId() + ".");
        boolean sameType = (expected instanceof Ride && restored instanceof Ride)
                || (expected instanceof Show && restored instanceof Show);
        check(sameType && restored.getId().equals(expected.getId())
                && restored.getName().equals(expected.getName()) && restored.getCapacity() == expected.getCapacity()
                && restored.getCycleCount() == expected.getCycleCount(), "Restored attraction fields differ.");
        if (expected instanceof Ride) {
            Ride expectedRide = (Ride) expected;
            Ride restoredRide = (Ride) restored;
            check(restoredRide.isUnderInspection() == expectedRide.isUnderInspection()
                    && restoredRide.isSuspended() == expectedRide.isSuspended()
                    && restoredRide.getLastInspectionResult().equals(expectedRide.getLastInspectionResult()),
                    "Restored ride inspection fields differ.");
            check(restoredRide.getMinimumAge() == expectedRide.getMinimumAge()
                    && restoredRide.getMaximumAge() == expectedRide.getMaximumAge()
                    && restoredRide.getMinimumHeightCm() == expectedRide.getMinimumHeightCm(),
                    "Restored ride eligibility rules differ.");
        }
        Staff expectedOperator = expected.getOperator();
        Staff restoredOperator = restored.getOperator();
        check(restoredOperator != null && restoredOperator != expectedOperator
                && restoredOperator.getId() == expectedOperator.getId()
                && restoredOperator.getName().equals(expectedOperator.getName())
                && restoredOperator.getAge() == expectedOperator.getAge()
                && restoredOperator.getRole().equals(expectedOperator.getRole()), "Restored operator fields differ.");
        verifyVisitors(expected.getQueueSnapshot(), restored.getQueueSnapshot());
        verifyVisitors(expected.getHistorySnapshot(), restored.getHistorySnapshot());
    }

    // Compare the visitor details as well as the order.
    private static void verifyVisitors(List<Visitor> expected, List<Visitor> restored) {
        check(expected.size() == restored.size(), "Restored visitor list size differs.");
        for (int i = 0; i < expected.size(); i++) {
            verifyVisitor(expected.get(i), restored.get(i), "visitor at position " + (i + 1));
        }
    }

    private static void verifyVisitor(Visitor expected, Visitor restored, String description) {
        check(restored != null && restored != expected && expected.sameProfile(restored),
                "Restored fields differ for " + description + ".");
    }

    // Runs one cycle per attraction and checks the totals after both workers finish.
    private static void test8() {
        printPartHeading(8, "Concurrent operation");
        Park park = new Park();
        Ride ride = new Ride("R08", "Spin Tower", 2);
        Show show = new Show("S08", "Ocean Lights", 4);
        ride.assignOperator(new Staff(801, "Ellis King", 31, "Ride operator"));
        show.assignOperator(new Staff(802, "Dana Reed", 35, "Show operator"));
        park.registerAttraction(ride);
        park.registerAttraction(show);

        registerVisitors(park, new Visitor[]{
            new Visitor(81, "Cam", 28, "Day Pass"),
            new Visitor(82, "Ari", 17, "Day Pass"),
            new Visitor(86, "Kai", 25, "Day Pass"),
            new Visitor(83, "Indigo", 21, "Evening Pass"),
            new Visitor(84, "Micah", 25, "Day Pass"),
            new Visitor(85, "Reese", 20, "Annual Pass")
        });
        check(park.enqueueVisitor("R08", 81) && park.enqueueVisitor("R08", 82) && park.enqueueVisitor("R08", 86),
                "Three registered visitors should join the ride.");
        check(park.enqueueVisitor("S08", 83) && park.enqueueVisitor("S08", 84) && park.enqueueVisitor("S08", 85),
                "Three registered visitors should join the show.");
        int admissions = ParkOperations.runConcurrentCycles(park, 2, 5, TimeUnit.SECONDS);
        check(admissions == 5, "The workers should complete the round and report five admissions.");
        long total = park.getTotalAdmissions();
        check(total == 5 && ride.getVisitCount() == 2 && show.getVisitCount() == 3,
                "The workers should finish with 2 ride admissions and 3 show admissions, for a park total of 5.");
        check(ride.getQueueSnapshot().size() == 1 && show.getQueueSnapshot().isEmpty(),
                "Only one of the ride's visitors should remain waiting.");
        System.out.println("[CHECK] Ride " + ride.getVisitCount() + " + Show " + show.getVisitCount()
                + " = park total " + total + ".");
        System.out.println("[RESULT] Part 8 PASS");
    }

    private static void registerVisitors(Park park, Visitor[] visitors) {
        for (Visitor visitor : visitors) {
            check(park.registerVisitor(visitor), "Could not register visitor " + visitor.getId() + ".");
        }
    }

    private static void verifyLockedMeasurements(Visitor visitor) {
        int age = visitor.getAge();
        int height = visitor.getHeightCm();
        expectIllegalState("Visitor " + visitor.getId() + " change age",
                () -> visitor.setAge(age + 1));
        expectIllegalState("Visitor " + visitor.getId() + " change height",
                () -> visitor.setHeightCm(height + 1));
        check(age == visitor.getAge() && height == visitor.getHeightCm(), "Locked measurements should stay the same.");
    }

    private static void expectIllegalArgument(String operation, boolean logRejection, Runnable action) {
        try {
            action.run();
        } catch (IllegalArgumentException e) {
            if (logRejection) {
                System.out.println("[REFUSED] " + operation + ": " + e.getMessage());
            }
            return;
        }
        throw new IllegalStateException(operation + " should have been rejected.");
    }

    private static void expectIllegalState(String operation, Runnable action) {
        try {
            action.run();
        } catch (IllegalStateException e) {
            return;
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