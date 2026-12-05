// InspectionState

import java.util.Objects;

/**
 * Stores the inspection lifecycle shared through composition by rides and toilets.
 */
final class InspectionState {
    private boolean underInspection;
    private boolean suspended;
    private String lastResult = "No completed inspection.";

    // Starts with an open facility and no completed inspection.
    InspectionState() {
    }

    // Starts an inspection unless one is already in progress.
    boolean begin(String name) {
        if (underInspection) {
            System.out.println("[REFUSED] " + name + " is already closed for inspection.");
            return false;
        }
        underInspection = true;
        System.out.println("[UPDATE] " + name + " closed for inspection.");
        return true;
    }

    // Reports whether an inspection is in progress.
    boolean isUnderInspection() {
        return underInspection;
    }

    boolean isSuspended() {
        return suspended;
    }

    // A failed inspection keeps the facility closed until a successful reinspection.
    void finish(String name, Staff inspector, boolean passed) {
        if (!underInspection) {
            throw new IllegalStateException("No inspection is in progress for " + name + ".");
        }
        Objects.requireNonNull(inspector, "Inspector");
        String outcome = passed ? "PASS" : "FAIL";
        lastResult = outcome + " by " + inspector.getName() + " (staff " + inspector.getId() + ")";
        underInspection = false;
        suspended = !passed;
        String status = passed ? "reopened after inspection" : "suspended after inspection";
        System.out.println("[UPDATE] " + name + " " + status + ". Result: " + lastResult + ".");
    }

    // Returns the outcome saved when the last inspection finished.
    String getLastResult() {
        return lastResult;
    }

    // Restores a ride's inspection state without beginning or completing an inspection.
    void restore(boolean closed, boolean suspended, String result) {
        lastResult = Person.requireText(result, "Last inspection result");
        underInspection = closed;
        this.suspended = suspended;
    }
}