// Attraction

import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.Collections;
import java.util.Iterator;
import java.util.List;
import java.util.Objects;
import java.util.Queue;

/**
 * Provides the shared waiting line, visit history and cycle logic for park attractions.
 */
public abstract class Attraction {
    private final String id;
    private String name;
    private int capacity;
    private Staff operator;
    private int cycleCount;
    private Park park; // Guarded by this attraction's monitor.
    private final Queue<Visitor> waitingLine = new ArrayDeque<>();
    private final ArrayList<Visitor> history = new ArrayList<>();

    /**
     * Creates an attraction with an empty queue and history.
     *
     * @param id the nonblank attraction identifier
     * @param name the nonblank attraction name
     * @param capacity the positive number of seats per cycle
     * @throws IllegalArgumentException if the ID, name or capacity is invalid
     */
    protected Attraction(String id, String name, int capacity) {
        this.id = Person.requireText(id, "Attraction ID");
        this.name = Person.requireText(name, "Attraction name");
        this.capacity = requireCapacity(capacity);
    }

    /**
     * Gets the permanent identifier used to register and find this attraction.
     *
     * @return the attraction ID
     */
    public final String getId() {
        return id;
    }

    /**
     * Gets the name displayed for this attraction.
     *
     * @return the attraction name
     */
    public final synchronized String getName() {
        return name;
    }

    /**
     * Changes the displayed name.
     *
     * @param name the new name, which must contain text
     */
    public final synchronized void setName(String name) {
        String previous = this.name;
        this.name = Person.requireText(name, "Attraction name");
        System.out.println("[UPDATE] " + id + " name: " + previous + " -> " + this.name + ".");
    }

    /**
     * Gets the maximum number of visitors served in one cycle.
     *
     * @return the number of places per cycle
     */
    public final synchronized int getCapacity() {
        return capacity;
    }

    /**
     * Changes the number of places available in future cycles.
     *
     * @param capacity the new capacity, which must be positive
     */
    public final synchronized void setCapacity(int capacity) {
        int previous = this.capacity;
        this.capacity = requireCapacity(capacity);
        System.out.println("[UPDATE] " + id + " capacity: " + previous + " -> " + this.capacity + ".");
    }

    /**
     * Gets the staff member currently assigned to this attraction.
     *
     * @return the assigned operator, or {@code null} if the attraction has no operator
     */
    public final synchronized Staff getOperator() {
        return operator;
    }

    /**
     * Assigns an operator for future cycles using the park's roster when registered.
     *
     * @param operator the staff member to assign, which must not be null
     */
    public final void assignOperator(Staff operator) {
        Objects.requireNonNull(operator, "Operator");
        Park owner;
        synchronized (this) {
            owner = park;
            if (owner == null) {
                updateOperator(operator);
                return;
            }
        }
        owner.assignOperator(this, operator);
    }

    // Accepts a standalone assignment or an operator resolved by the park.
    final synchronized void updateOperator(Staff operator) {
        String previous = this.operator == null ? "none" : "staff " + this.operator.getId();
        this.operator = operator;
        System.out.println("[UPDATE] " + id + " operator: " + previous + " -> staff "
                + operator.getId() + " (" + operator.getName() + ").");
    }

    /**
     * Removes the current operator if one is assigned.
     */
    public final synchronized void removeOperator() {
        if (operator == null) {
            System.out.println("[REFUSED] " + id + " has no operator to remove.");
            return;
        }
        int previousOperator = operator.getId();
        operator = null;
        System.out.println("[UPDATE] " + id + " operator: staff " + previousOperator + " -> none.");
    }

    /**
     * Screens a visitor and joins the queue once per visitor ID. Park attractions use the registered profile.
     *
     * @param visitor the visitor joining the line, which must not be null
     * @return whether the visitor was accepted
     */
    public final boolean enqueueVisitor(Visitor visitor) {
        Objects.requireNonNull(visitor, "Visitor");
        Park owner;
        synchronized (this) {
            owner = park;
            if (owner == null) {
                return screenAndQueue(visitor);
            }
        }
        return owner.enqueueVisitor(id, visitor.getId());
    }

    final synchronized boolean screenAndQueue(Visitor visitor) {
        String refusal = isWaiting(visitor) ? "visitor is already waiting in this queue"
                : getQueueRefusalReason(visitor);
        if (refusal != null) {
            System.out.println("[REFUSED] " + id + " refused to queue visitor " + visitor.getId() + ": " + refusal + ".");
            return false;
        }
        appendToQueue(visitor);
        System.out.println("[UPDATE] " + id + " queued " + visitor.getName() + " (visitor " + visitor.getId() + ").");
        return true;
    }

    // Called after the queue requirements have been checked.
    final synchronized void appendToQueue(Visitor visitor) {
        if (visitor.hasHealthWarning()) {
            System.out.println("[CHECK] " + id + " health warning for visitor " + visitor.getId() + ": declared health concern.");
        }
        waitingLine.offer(visitor);
    }

    /**
     * Supplies an attraction-specific eligibility refusal.
     *
     * @param visitor the visitor to screen
     * @return the reason for refusal, or {@code null} if eligible
     */
    protected String getQueueRefusalReason(Visitor visitor) {
        return null;
    }

    /**
     * Takes the first visitor from the waiting line.
     *
     * @return the next visitor, or {@code null} if the line is empty
     */
    public final Visitor dequeueVisitor() {
        Park owner;
        synchronized (this) {
            owner = park;
            if (owner == null) {
                return pollQueue();
            }
        }
        return owner.dequeueVisitor(this);
    }

    final synchronized Visitor pollQueue() {
        Visitor visitor = waitingLine.poll();
        if (visitor == null) {
            System.out.println("[REFUSED] " + id + " cannot dequeue a visitor because the queue is empty.");
        } else {
            System.out.println("[UPDATE] " + id + " dequeued " + visitor.getName() + " (visitor " + visitor.getId() + ").");
        }
        return visitor;
    }

    /**
     * Cancels the first matching queue entry after confirmation, preserving the remaining order.
     *
     * @param visitorId the ID of the visitor who wants to leave the queue
     * @param confirmed whether the visitor confirmed the cancellation
     * @return whether a matching entry was removed
     */
    public final boolean cancelQueueByVisitorId(int visitorId, boolean confirmed) {
        Park owner;
        synchronized (this) {
            owner = park;
            if (owner == null) {
                return cancelQueueEntry(visitorId, confirmed);
            }
        }
        return owner.cancelQueue(id, visitorId, confirmed);
    }

    final synchronized boolean cancelQueueEntry(int visitorId, boolean confirmed) {
        if (!confirmed) {
            System.out.println("[REFUSED] " + id + " kept queue entry for visitor " + visitorId + ": cancellation was declined.");
            return false;
        }
        Visitor visitor = removeQueueEntry(visitorId);
        if (visitor == null) {
            System.out.println("[REFUSED] " + id + " could not cancel a queue entry for visitor " + visitorId + ": visitor is not waiting.");
            return false;
        }
        System.out.println("[UPDATE] " + id + " cancelled the queue entry for " + visitor.getName() + " (visitor " + visitorId + ").");
        return true;
    }

    final synchronized Visitor removeQueueEntry(int visitorId) {
        Iterator<Visitor> visitors = waitingLine.iterator();
        while (visitors.hasNext()) {
            Visitor visitor = visitors.next();
            if (visitor.getId() == visitorId) {
                visitors.remove();
                return visitor;
            }
        }
        return null;
    }

    final synchronized boolean isWaiting(Visitor visitor) {
        return waitingLine.contains(visitor);
    }

    /**
     * Prints the waiting line in the order visitors joined.
     */
    public final synchronized void printQueue() {
        System.out.println("[CHECK] " + id + " queue (" + waitingLine.size() + "):");
        if (waitingLine.isEmpty()) {
            System.out.println("[CHECK]   (empty)");
            return;
        }
        Iterator<Visitor> visitors = waitingLine.iterator();
        while (visitors.hasNext()) {
            Visitor visitor = visitors.next();
            System.out.println("[CHECK]   Visitor " + visitor.getId() + " " + visitor.getName());
        }
    }

    /**
     * Prints the current cycle count, queue and history as one snapshot.
     *
     * @param label the reason for displaying the snapshot
     */
    public final synchronized void printState(String label) {
        System.out.println("[CHECK] " + label + " (" + id + "): cycles " + cycleCount);
        printQueue();
        printHistory();
    }

    /**
     * Copies the waiting line in arrival order.
     *
     * @return an unmodifiable list of the visitors currently waiting
     */
    public final synchronized List<Visitor> getQueueSnapshot() {
        return Collections.unmodifiableList(new ArrayList<>(waitingLine));
    }

    /**
     * Records an admission. Park attractions use the active, canonical visitor profile.
     *
     * @param visitor the visitor admitted, which must not be null
     */
    public final void recordVisit(Visitor visitor) {
        Objects.requireNonNull(visitor, "Visitor");
        Park owner;
        synchronized (this) {
            owner = park;
            if (owner == null) {
                addVisit(visitor);
                return;
            }
        }
        owner.recordVisit(this, visitor.getId());
    }

    final synchronized void addVisit(Visitor visitor) {
        history.add(visitor);
        System.out.println("[UPDATE] " + id + " recorded a visit for " + visitor.getName() + " (visitor "
                + visitor.getId() + ").");
    }

    final synchronized Park getPark() {
        return park;
    }

    // Park has checked ownership and resolved the operator and each visitor.
    final synchronized void attachToPark(Park owner, Staff operator, List<Visitor> queue, List<Visitor> visits) {
        waitingLine.clear();
        waitingLine.addAll(queue);
        history.clear();
        history.addAll(visits);
        this.operator = operator;
        park = owner;
    }

    /**
     * Looks up a visitor ID in the admission history.
     *
     * @param visitor the visitor whose ID to check, which must not be null
     * @return {@code true} if the ID appears in the history
     */
    public final synchronized boolean hasServed(Visitor visitor) {
        Objects.requireNonNull(visitor, "Visitor");
        boolean found = history.contains(visitor);
        System.out.println("[CHECK] " + id + " history contains visitor " + visitor.getId() + ": " + found);
        return found;
    }

    /**
     * Counts all recorded admissions, including repeat visits by the same person.
     *
     * @return the number of history entries
     */
    public final synchronized int getVisitCount() {
        return history.size();
    }

    /**
     * Counts visits by ID, including repeat visits and visits before deregistration.
     *
     * @param visitor the visitor whose admissions to count
     * @return the number of matching history entries
     */
    public final synchronized int getVisitCountFor(Visitor visitor) {
        return Collections.frequency(history, Objects.requireNonNull(visitor, "Visitor"));
    }

    /**
     * Copies the visit history in admission order.
     *
     * @return an unmodifiable list of recorded visits
     */
    public final synchronized List<Visitor> getHistorySnapshot() {
        return Collections.unmodifiableList(new ArrayList<>(history));
    }

    /**
     * Copies the visit history and orders it from youngest to oldest.
     *
     * @return an unmodifiable list ordered by age
     */
    public final synchronized List<Visitor> getHistoryByAge() {
        // Sort a copy to preserve the order of admission in the history.
        List<Visitor> sorted = new ArrayList<>(history);
        Collections.sort(sorted);
        return Collections.unmodifiableList(sorted);
    }

    /**
     * Copies the visit history and orders it by name, then by ID for matching names.
     *
     * @return an unmodifiable list ordered by name and ID
     */
    public final synchronized List<Visitor> getHistoryByNameThenId() {
        List<Visitor> sorted = new ArrayList<>(history);
        Collections.sort(sorted, Visitor.BY_NAME_THEN_ID);
        return Collections.unmodifiableList(sorted);
    }

    /**
     * Prints the attraction ID and its total number of admissions.
     */
    public final void printVisitCount() {
        System.out.println("[CHECK] " + id + " visit total: " + getVisitCount());
    }

    /**
     * Prints the visit history in admission order.
     */
    public final void printHistory() {
        printHistory("in admission order", getHistorySnapshot());
    }

    /**
     * Prints the visit history from youngest to oldest.
     */
    public final void printHistoryByAge() {
        printHistory("by age", getHistoryByAge());
    }

    /**
     * Prints the visit history by name, then by ID for matching names.
     */
    public final void printHistoryByNameThenId() {
        printHistory("by name and then ID", getHistoryByNameThenId());
    }

    // Prints the supplied history in its current order.
    private void printHistory(String order, List<Visitor> entries) {
        System.out.println("[CHECK] " + id + " history " + order + ":");
        if (entries.isEmpty()) {
            System.out.println("[CHECK]   (empty)");
            return;
        }
        Iterator<Visitor> visitors = entries.iterator();
        while (visitors.hasNext()) {
            Visitor visitor = visitors.next();
            System.out.println("[CHECK]   Visitor " + visitor.getId() + " " + visitor.getName()
                    + ", age " + visitor.getAge() + ", ticket " + visitor.getTicketType());
        }
    }

    /**
     * Counts completed cycles, including shows that ran with an empty audience.
     *
     * @return the number of completed cycles
     */
    public final synchronized int getCycleCount() {
        return cycleCount;
    }

    /**
     * Runs one cycle if the attraction's opening rules allow it.
     *
     * @return the number of visitors served, {@code 0} for a completed cycle with no admissions
     *         such as an empty show, or {@code -1} if the cycle was refused
     */
    public final int runCycle() {
        Park owner;
        synchronized (this) {
            owner = park;
            if (owner == null) {
                return runLocalCycle();
            }
        }
        return owner.runCycle(this);
    }

    // Each worker owns one attraction. Publish the admissions after releasing its lock.
    final int runWorkerCycle() {
        int served = runLocalCycle();
        if (served > 0) {
            Park owner = getPark();
            owner.recordAdmissions(served);
        }
        return served;
    }

    private synchronized int runLocalCycle() {
        String refusalReason = getCycleRefusalReason();
        if (refusalReason != null) {
            System.out.println("[REFUSED] " + id + " refused to run: " + refusalReason + ".");
            return -1;
        }
        if (cycleCount == Integer.MAX_VALUE) {
            System.out.println("[REFUSED] " + id + " refused to run: cycle count has reached its limit.");
            return -1;
        }

        // Take only as many visitors as there are seats and people waiting.
        int served = Math.min(capacity, waitingLine.size());
        for (int i = 0; i < served; i++) {
            Visitor visitor = waitingLine.remove();
            history.add(visitor);
            System.out.println("[UPDATE] " + id + " served " + visitor.getName()
                    + " (visitor " + visitor.getId() + ").");
        }
        cycleCount++;
        System.out.println("[UPDATE] " + id + " completed cycle " + cycleCount + ": served " + served
                + ", waiting " + waitingLine.size() + ".");
        return served;
    }

    /**
     * Applies the opening rules specific to this attraction type.
     *
     * @return a refusal reason, or null when the cycle may proceed
     */
    protected abstract String getCycleRefusalReason();

    /**
     * Checks if anyone is waiting.
     *
     * @return {@code true} if at least one visitor is in the queue
     */
    protected final boolean hasWaitingVisitors() {
        return !waitingLine.isEmpty();
    }

    // Restore the history before the park counts it at registration.
    final synchronized void restoreProgress(int cycles, Staff operator, List<Visitor> queue, List<Visitor> previousVisits) {
        if (park != null || cycleCount != 0 || !waitingLine.isEmpty() || !history.isEmpty()) {
            throw new IllegalStateException("Progress can only be restored to an unused, unregistered attraction.");
        }
        if (cycles < 0 || Collections.frequency(queue, null) > 0 || Collections.frequency(previousVisits, null) > 0) {
            throw new IllegalArgumentException("Invalid attraction progress.");
        }

        // Copy the saved lists in their original order.
        cycleCount = cycles;
        this.operator = operator;
        waitingLine.addAll(queue);
        history.addAll(previousVisits);
    }

    // Validates the capacity before construction or assignment.
    private static int requireCapacity(int capacity) {
        if (capacity <= 0) {
            throw new IllegalArgumentException("Attraction capacity must be positive.");
        }
        return capacity;
    }
}