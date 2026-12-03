// InspectionState

import java.util.Objects;

/**
 * Stores the inspection lifecycle shared through composition by rides and toilets.
 */
final class InspectionState {
    private boolean underInspection;
    private String lastResult = "No completed inspection.";

    // Starts with an open facility and no completed inspection.
    InspectionState() {
    }

    // Starts an inspection unless one is already in progress.
    boolean begin(String name) {
        if (underInspection) {
            System.out.println(name + " is already closed for inspection.");
            return false;
        }
        underInspection = true;
        System.out.println(name + " closed for inspection.");
        return true;
    }

    // Reports whether access is currently blocked.
    boolean isUnderInspection() {
        return underInspection;
    }

    // Records the outcome before reopening the object.
    void finish(String name, Staff inspector, boolean passed) {
        if (!underInspection) {
            throw new IllegalStateException("No inspection is in progress for " + name + ".");
        }
        Objects.requireNonNull(inspector, "Inspector");
        String outcome = passed ? "PASS" : "FAIL";
        lastResult = outcome + " by " + inspector.getName() + " (staff " + inspector.getId() + ")";
        underInspection = false;
        System.out.println(name + " reopened after inspection. Result: " + lastResult + ".");
    }

    // Returns the outcome saved when the last inspection finished.
    String getLastResult() {
        return lastResult;
    }

}
