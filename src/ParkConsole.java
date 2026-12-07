import java.io.File;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.Map;
import java.util.Scanner;
import java.util.Set;
import java.util.concurrent.TimeUnit;
import java.util.function.Consumer;

/**
 * Handles console input and keeps the interactive park across menu changes.
 */
final class ParkConsole {
    private static final int START_INSPECTION = 7;
    private static final int FINISH_INSPECTION = 8;
    private static final int INSPECT_NOW = 9;
    private static final int VIEW_INSPECTION_STATUS = 10;

    private final Scanner input;
    private Park currentPark;

    ParkConsole(Scanner input) {
        this.input = input;
    }

    void open() {
        if (currentPark == null) {
            startSamplePark();
        }
        runMenu("Interactive Park Management", "Return to System Menu", choice -> openCategory(choice),
                new String[]{"Part 1 - People and visitor profiles", "Part 2 - Facilities and inspection",
                    "Part 3 - Waiting lines and transfer", "Part 4 - Visit history and sorting",
                    "Part 5 - Eligibility and operating cycles", "Part 6 - Registration and park attendance",
                    "Part 7 - Backup and restore", "Part 8 - Concurrent operation"});
    }

    int choose(String title, String back, String[] options) {
        System.out.println("=== " + title + " ===");
        for (int i = 0; i < options.length; i++) {
            System.out.println((i + 1) + ". " + options[i]);
        }
        System.out.println("0. " + back);
        return readInt("Choice", 0, options.length);
    }

    private void runMenu(String title, String back, Consumer<Integer> handle, String[] options) {
        int choice;
        while ((choice = choose(title, back, options)) != 0) {
            try {
                handle.accept(choice);
            } catch (IllegalArgumentException | IllegalStateException e) {
                System.out.println("[REFUSED] " + e.getMessage());
            }
        }
    }

    private void openCategory(int category) {
        String back = "Return to Interactive Park Management";
        switch (category) {
            case 1:
                runMenu("Part 1 - People and Visitor Profiles", back, choice -> visitorAction(choice),
                        new String[]{"Register visitor", "Find active visitor", "View visitor profiles by ID",
                            "View visitor profiles by age", "Change visitor name", "Change visitor ticket",
                            "Try changing visitor age", "Try changing visitor height", "Register staff",
                            "Find staff by ID", "List staff"});
                break;
            case 2:
                runMenu("Part 2 - Facilities and Inspection", back, choice -> facilityAction(choice),
                        new String[]{"List facilities", "Register a facility", "Find a facility",
                            "Modify a facility", "Assign an operator", "Remove an operator", "Start an inspection",
                            "Finish an inspection", "Inspect or reinspect now", "View inspection status"});
                break;
            case 3:
                runMenu("Part 3 - Waiting Lines and Transfer", back, choice -> queueAction(choice),
                        new String[]{"Join queue", "View queue", "Cancel a queue entry", "Transfer to another queue",
                            "Take the next waiting visitor"});
                break;
            case 4:
                runMenu("Part 4 - Visit History and Sorting", back, choice -> reportAction(choice),
                        new String[]{"View admission history and visit count", "Check whether a visitor was served",
                            "Print history by age", "Print history by name then ID"});
                break;
            case 5:
                runMenu("Part 5 - Eligibility and Operating Cycles", back, choice -> operationAction(choice),
                        new String[]{"Set ride eligibility", "Operate one cycle"});
                break;
            case 6:
                runMenu("Part 6 - Registration and Park Attendance", back, choice -> parkAction(choice),
                        new String[]{"Register a facility", "Find a facility", "View park totals",
                            "View visits by visitor ID, including deregistered visitors", "Deregister visitor",
                            "Re-register visitor"});
                break;
            case 7:
                runMenu("Part 7 - Backup and Restore", back, choice -> sessionAction(choice),
                        new String[]{"Save the current park", "Restore a park backup", "View the current park summary",
                            "Start a new sample park", "View attraction details, including restored data"});
                break;
            case 8:
                runMenu("Part 8 - Concurrent Operation", back, choice -> runConcurrentRound(),
                        new String[]{"Run one concurrent round"});
                break;
            default:
                throw new IllegalStateException("Unexpected category.");
        }
    }

    private void visitorAction(int choice) {
        switch (choice) {
            case 1:
                currentPark.registerVisitor(new Visitor(visitorId(), readText("Name"),
                        readInt("Age", 0, Person.MAX_AGE), readText("Ticket type"),
                        readInt("Height in centimetres", 1, Visitor.MAX_HEIGHT_CM),
                        confirm("Declare a health concern")));
                break;
            case 2:
                Visitor visitor = selectVisitor(true);
                if (visitor != null) {
                    printVisitor(visitor, true);
                }
                break;
            case 3:
                printVisitorProfiles(false);
                break;
            case 4:
                printVisitorProfiles(true);
                break;
            case 5:
                currentPark.updateVisitorName(visitorId(), readText("New name"));
                break;
            case 6:
                currentPark.updateVisitorTicket(visitorId(), readText("New ticket type"));
                break;
            case 7:
                changeMeasurement(true);
                break;
            case 8:
                changeMeasurement(false);
                break;
            case 9:
                currentPark.registerStaff(new Staff(staffId(), readText("Name"),
                        readInt("Age", 0, Person.MAX_AGE), readText("Role")));
                break;
            case 10:
                Staff staff = selectStaff();
                if (staff != null) {
                    System.out.println("[CHECK] " + staff);
                }
                break;
            case 11:
                printStaff();
                break;
            default:
                throw new IllegalStateException("Unexpected visitor operation.");
        }
    }

    private void printVisitorProfiles(boolean byAge) {
        Map<Integer, Visitor> profiles = currentPark.getVisitorProfiles();
        Set<Integer> activeIds = currentPark.getRegisteredVisitorIds();
        List<Integer> ids = new ArrayList<>(profiles.keySet());
        Collections.sort(ids);
        List<Visitor> visitors = new ArrayList<>();
        for (int id : ids) {
            visitors.add(profiles.get(id));
        }
        if (byAge) {
            Collections.sort(visitors);
        }
        String order = byAge ? " by age" : " by ID";
        System.out.println("[CHECK] Visitor profiles" + order + ": " + visitors.size()
                + ", active: " + activeIds.size() + ".");
        for (Visitor visitor : visitors) {
            printVisitor(visitor, activeIds.contains(visitor.getId()));
        }
    }

    private static void printVisitor(Visitor visitor, boolean active) {
        System.out.println("[CHECK] " + visitor + ", registration: " + (active ? "active" : "inactive") + ".");
    }

    private void changeMeasurement(boolean age) {
        Visitor visitor = selectVisitor(false);
        if (visitor == null) {
            return;
        }
        String field = age ? "age" : "height";
        // Let the business setters demonstrate both out-of-range and locked values.
        int value = readInt("New " + field, Integer.MIN_VALUE, Integer.MAX_VALUE);
        try {
            if (age) {
                visitor.setAge(value);
            } else {
                visitor.setHeightCm(value);
            }
        } catch (IllegalArgumentException | IllegalStateException e) {
            int retained = age ? visitor.getAge() : visitor.getHeightCm();
            System.out.println("[REFUSED] Visitor " + visitor.getId() + " " + field + " change: " + e.getMessage()
                    + " Kept " + retained + (age ? " years." : " cm."));
        }
    }

    private void queueAction(int choice) {
        switch (choice) {
            case 1: {
                String attractionId = readText("Attraction ID");
                if (currentPark.enqueueVisitor(attractionId, visitorId())) {
                    currentPark.findAttraction(attractionId).printQueue();
                }
                break;
            }
            case 2:
                withAttraction(attraction -> attraction.printQueue());
                break;
            case 3: {
                String attractionId = readText("Attraction ID");
                int id = visitorId();
                boolean confirmed = confirm("Cancel visitor " + id + "'s queue entry at " + attractionId + "?");
                currentPark.cancelQueue(attractionId, id, confirmed);
                break;
            }
            case 4:
                transfer();
                break;
            case 5:
                withAttraction(attraction -> attraction.dequeueVisitor());
                break;
            default:
                throw new IllegalStateException("Unexpected queue operation.");
        }
    }

    private void transfer() {
        int id = visitorId();
        String source = readText("Current attraction ID");
        String target = readText("Destination attraction ID");
        boolean confirmed = confirm("Move visitor " + id + " from " + source
                + " to the back of the " + target + " queue?");
        if (currentPark.transferVisitor(source, target, id, confirmed)) {
            currentPark.findAttraction(target).printQueue();
        }
    }

    private void facilityAction(int choice) {
        switch (choice) {
            case 1:
                printFacilities();
                break;
            case 2:
                registerFacility();
                break;
            case 3:
                findOrModifyFacility(false);
                break;
            case 4:
                findOrModifyFacility(true);
                break;
            case 5:
                withAttraction(attraction -> {
                    Staff operator = selectStaff();
                    if (operator != null) {
                        attraction.assignOperator(operator);
                    }
                });
                break;
            case 6:
                withAttraction(attraction -> attraction.removeOperator());
                break;
            case START_INSPECTION:
            case FINISH_INSPECTION:
            case INSPECT_NOW:
            case VIEW_INSPECTION_STATUS:
                inspect(choice);
                break;
            default:
                throw new IllegalStateException("Unexpected facility operation.");
        }
    }

    private void registerFacility() {
        int type = readInt("Facility type (1 Ride, 2 Show, 3 Toilet)", 1, 3);
        String id = readText("New facility ID");
        String name = readText("Facility name");
        if (type == 3) {
            currentPark.registerToilet(new Toilet(id, name));
            return;
        }
        int capacity = readInt("Capacity", 1, Integer.MAX_VALUE);
        Attraction attraction = type == 1 ? new Ride(id, name, capacity) : new Show(id, name, capacity);
        currentPark.registerAttraction(attraction);
    }

    private void findOrModifyFacility(boolean modify) {
        String id = readText("Facility ID");
        Attraction attraction = currentPark.findAttraction(id);
        if (attraction != null) {
            if (modify) {
                String name = readText("New name");
                int capacity = readInt("New capacity", 1, Integer.MAX_VALUE);
                attraction.setName(name);
                attraction.setCapacity(capacity);
            } else {
                printAttraction(attraction);
            }
            return;
        }
        Toilet toilet = currentPark.findToilet(id);
        if (toilet == null) {
            System.out.println("[REFUSED] Unknown facility " + id + ".");
        } else if (modify) {
            toilet.setName(readText("New name"));
        } else {
            printToilet(toilet);
        }
    }

    private void setEligibility(Attraction attraction) {
        if (!(attraction instanceof Ride)) {
            System.out.println("[REFUSED] " + attraction.getId() + " is not a ride.");
            return;
        }
        int minimumAge = readInt("Minimum age", 0, Person.MAX_AGE);
        int maximumAge = readInt("Maximum age", minimumAge, Person.MAX_AGE);
        int minimumHeight = readInt("Minimum height in centimetres", 1, Visitor.MAX_HEIGHT_CM);
        ((Ride) attraction).setEligibilityRules(minimumAge, maximumAge, minimumHeight);
    }

    private void inspect(int action) {
        String id = readText("Ride or toilet ID");
        Attraction attraction = currentPark.findAttraction(id);
        Inspectable target = attraction instanceof Inspectable ? (Inspectable) attraction : currentPark.findToilet(id);
        if (target == null) {
            System.out.println("[REFUSED] " + id + " is not a registered Ride or Toilet.");
            return;
        }
        if (action == VIEW_INSPECTION_STATUS) {
            System.out.println("[CHECK] " + id + " inspection: " + inspectionStatus(target) + ".");
        } else if (action == START_INSPECTION) {
            target.beginInspection();
        } else {
            Staff inspector = selectStaff();
            if (inspector == null) {
                return;
            }
            boolean passed = confirm("Did the inspection pass (n records FAIL)");
            if (action == FINISH_INSPECTION) {
                target.finishInspection(inspector, passed);
            } else {
                inspector.inspect(target, passed);
            }
        }
    }

    private void printFacilities() {
        for (Attraction attraction : currentPark.getAttractions()) {
            printAttraction(attraction);
        }
        Map<String, Toilet> toilets = currentPark.getToilets();
        List<String> toiletIds = new ArrayList<>(toilets.keySet());
        Collections.sort(toiletIds);
        for (String id : toiletIds) {
            printToilet(toilets.get(id));
        }
    }

    private void printStaff() {
        Map<Integer, Staff> staff = currentPark.getStaffProfiles();
        List<Integer> staffIds = new ArrayList<>(staff.keySet());
        Collections.sort(staffIds);
        for (int id : staffIds) {
            System.out.println("[CHECK] " + staff.get(id));
        }
    }

    private static void printAttraction(Attraction attraction) {
        Staff operator = attraction.getOperator();
        String staffed = operator == null ? "none" : Integer.toString(operator.getId());
        String detail = "";
        if (attraction instanceof Ride) {
            Ride ride = (Ride) attraction;
            detail = ", ages " + ride.getMinimumAge() + "-" + ride.getMaximumAge()
                    + ", minimum height " + ride.getMinimumHeightCm() + " cm, " + inspectionStatus(ride);
        }
        System.out.println("[CHECK] " + attraction.getClass().getSimpleName() + " " + attraction.getId()
                + " (" + attraction.getName() + "), capacity " + attraction.getCapacity()
                + ", operator " + staffed + detail + ".");
    }

    private static void printToilet(Toilet toilet) {
        System.out.println("[CHECK] Toilet " + toilet.getId() + " (" + toilet.getName() + "), "
                + inspectionStatus(toilet) + ".");
    }

    private static String inspectionStatus(Inspectable target) {
        String state = target.isUnderInspection() ? "in progress" : "open";
        if (target.isSuspended()) {
            state = target.isUnderInspection() ? "reinspection in progress, still suspended" : "suspended after FAIL";
        }
        return state + ", last result: " + target.getLastInspectionResult();
    }

    private void reportAction(int choice) {
        switch (choice) {
            case 1:
                withAttraction(attraction -> {
                    attraction.printVisitCount();
                    attraction.printHistory();
                });
                break;
            case 2:
                withAttraction(attraction -> {
                    Visitor visitor = selectVisitor(false);
                    if (visitor != null) {
                        attraction.hasServed(visitor);
                    }
                });
                break;
            case 3:
                withAttraction(attraction -> attraction.printHistoryByAge());
                break;
            case 4:
                withAttraction(attraction -> attraction.printHistoryByNameThenId());
                break;
            default:
                throw new IllegalStateException("Unexpected report operation.");
        }
    }

    private void operationAction(int choice) {
        switch (choice) {
            case 1:
                withAttraction(attraction -> setEligibility(attraction));
                break;
            case 2:
                withAttraction(attraction -> {
                    attraction.printState("Before cycle");
                    int served = attraction.runCycle();
                    attraction.printState(served < 0 ? "After refused cycle" : "After cycle");
                });
                break;
            default:
                throw new IllegalStateException("Unexpected operation choice.");
        }
    }

    private void parkAction(int choice) {
        switch (choice) {
            case 1:
                registerFacility();
                break;
            case 2:
                findOrModifyFacility(false);
                break;
            case 3:
                printParkTotals();
                break;
            case 4:
                printVisitorVisits();
                break;
            case 5:
                currentPark.unregisterVisitor(visitorId());
                break;
            case 6:
                currentPark.reregisterVisitor(visitorId());
                break;
            default:
                throw new IllegalStateException("Unexpected park operation.");
        }
    }

    private void printParkTotals() {
        Map<String, Integer> counts = currentPark.getServiceCounts();
        List<String> ids = new ArrayList<>(counts.keySet());
        Collections.sort(ids);
        for (String id : ids) {
            System.out.println("[CHECK] " + id + " admissions: " + counts.get(id) + ".");
        }
        System.out.println("[CHECK] Park admissions: " + currentPark.getTotalAdmissions()
                + ", distinct visitors: " + currentPark.countDistinctVisitors() + ".");
    }

    private void printVisitorVisits() {
        Visitor visitor = selectVisitor(false);
        if (visitor == null) {
            return;
        }
        printVisitor(visitor, currentPark.findVisitor(visitor.getId()) != null);
        for (Attraction attraction : currentPark.getAttractions()) {
            System.out.println("[CHECK] " + attraction.getId() + " admissions for visitor " + visitor.getId()
                    + ": " + attraction.getVisitCountFor(visitor) + ".");
        }
    }

    private void sessionAction(int choice) {
        switch (choice) {
            case 1:
                ParkIO.save(currentPark, new File(readText("Backup file path")));
                break;
            case 2:
                Park restored = ParkIO.load(new File(readText("Backup file path")),
                        () -> confirm("Replace the current park with an empty park from this legacy backup"));
                if (restored != null) {
                    currentPark = restored;
                }
                break;
            case 3:
                System.out.println("[CHECK] Current park: " + currentPark.getAttractions().size() + " attractions, "
                        + currentPark.getToilets().size() + " toilets, " + currentPark.getStaffProfiles().size()
                        + " staff, " + currentPark.getRegisteredVisitorIds().size() + " active visitors, "
                        + currentPark.getVisitorProfiles().size() + " profiles, "
                        + currentPark.getTotalAdmissions() + " admissions.");
                break;
            case 4:
                if (confirm("Replace the current session with a new sample park")) {
                    startSamplePark();
                } else {
                    System.out.println("[CHECK] Existing park retained.");
                }
                break;
            case 5:
                withAttraction(attraction -> {
                    printAttraction(attraction);
                    attraction.printState("Current attraction state");
                });
                break;
            default:
                throw new IllegalStateException("Unexpected session operation.");
        }
    }

    private void runConcurrentRound() {
        int served = ParkOperations.runConcurrentCycles(currentPark, 2, 5, TimeUnit.SECONDS);
        if (served < 0) {
            System.out.println("[CHECK] This concurrent round did not complete.");
            return;
        }
        System.out.println("[CHECK] Round admissions: " + served + ".");
        System.out.println("[CHECK] Park total admissions: " + currentPark.getTotalAdmissions() + ".");
    }

    private void startSamplePark() {
        Park park = new Park();
        Staff operator = new Staff(901, "Ari Tan", 32, "Operator");
        park.registerStaff(operator);
        park.registerStaff(new Staff(902, "Sam Wu", 38, "Inspector"));
        Ride family = new Ride("R01", "Carousel", 2, 4, 100, 95);
        Ride thrill = new Ride("R02", "Sky Drop", 2, 12, 65, 140);
        Show show = new Show("S01", "Garden Theatre", 5);
        park.registerAttraction(family);
        park.registerAttraction(thrill);
        park.registerAttraction(show);
        park.registerToilet(new Toilet("T01", "North Restroom"));
        family.assignOperator(operator);
        thrill.assignOperator(operator);
        show.assignOperator(operator);
        currentPark = park;
        System.out.println("[CHECK] Available facility IDs: R01, R02, S01, T01. Staff IDs: 901, 902.");
    }

    private void withAttraction(Consumer<Attraction> action) {
        String id = readText("Attraction ID");
        Attraction attraction = currentPark.findAttraction(id);
        if (attraction == null) {
            System.out.println("[REFUSED] Unknown attraction " + id + ".");
        } else {
            action.accept(attraction);
        }
    }

    private Visitor selectVisitor(boolean activeOnly) {
        int id = visitorId();
        Visitor visitor = activeOnly ? currentPark.findVisitor(id) : currentPark.findVisitorProfile(id);
        if (visitor == null) {
            System.out.println("[REFUSED] Visitor " + id + (activeOnly ? " is not registered." : " has no profile."));
        }
        return visitor;
    }

    private Staff selectStaff() {
        int id = staffId();
        Staff staff = currentPark.findStaff(id);
        if (staff == null) {
            System.out.println("[REFUSED] Unknown staff ID " + id + ".");
        }
        return staff;
    }

    private int visitorId() {
        return readInt("Visitor ID", 1, Integer.MAX_VALUE);
    }

    private int staffId() {
        return readInt("Staff ID", 1, Integer.MAX_VALUE);
    }

    private String readText(String prompt) {
        while (true) {
            System.out.println("[CHECK] " + prompt + ":");
            String line = input.nextLine().strip();
            if (!line.isEmpty()) {
                return line;
            }
            System.out.println("[REFUSED] Enter nonblank text.");
        }
    }

    private int readInt(String prompt, int min, int max) {
        while (true) {
            String line = readText(prompt);
            try {
                int value = Integer.parseInt(line);
                if (value >= min && value <= max) {
                    return value;
                }
            } catch (NumberFormatException e) {
                // Use the same retry message for malformed numbers and values outside the range.
            }
            System.out.println("[REFUSED] Enter an integer from " + min + " through " + max + ".");
        }
    }

    private boolean confirm(String prompt) {
        while (true) {
            String answer = readText(prompt + " (y/n)");
            if ("y".equalsIgnoreCase(answer)) {
                return true;
            }
            if ("n".equalsIgnoreCase(answer)) {
                return false;
            }
            System.out.println("[REFUSED] Enter y or n.");
        }
    }
}