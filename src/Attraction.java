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
    public final String getName() {
        return name;
    }

    /**
     * Changes the displayed name.
     *
     * @param name the new name, which must contain text
     */
    public final void setName(String name) {
        this.name = Person.requireText(name, "Attraction name");
        System.out.println(id + " changed name to " + this.name + ".");
    }

    /**
     * Gets the maximum number of visitors served in one cycle.
     *
     * @return the number of places per cycle
     */
    public final int getCapacity() {
        return capacity;
    }

    /**
     * Changes the number of places available in future cycles.
     *
     * @param capacity the new capacity, which must be positive
     */
    public final void setCapacity(int capacity) {
        this.capacity = requireCapacity(capacity);
        System.out.println(id + " changed capacity to " + this.capacity + ".");
    }

    /**
     * Gets the staff member currently assigned to this attraction.
     *
     * @return the assigned operator, or {@code null} if the attraction has no operator
     */
    public final Staff getOperator() {
        return operator;
    }

    /**
     * Assigns an operator for future cycles.
     *
     * @param operator the staff member to assign, which must not be null
     */
    public final void assignOperator(Staff operator) {
        this.operator = Objects.requireNonNull(operator, "Operator");
        System.out.println(id + " assigned " + operator.getName() + " as operator.");
    }

    /**
     * Removes the current operator if one is assigned.
     */
    public final void removeOperator() {
        if (operator == null) {
            System.out.println(id + " has no operator to remove.");
            return;
        }
        String previousOperator = operator.getName();
        operator = null;
        System.out.println(id + " removed operator " + previousOperator + ".");
    }

    /**
     * Adds a visitor to the back of the waiting line.
     *
     * @param visitor the visitor joining the line, which must not be null
     */
    public final void enqueueVisitor(Visitor visitor) {
        waitingLine.offer(Objects.requireNonNull(visitor, "Visitor"));
        System.out.println(id + " queued " + visitor.getName() + " (visitor " + visitor.getId() + ").");
    }

    /**
     * Takes the first visitor from the waiting line.
     *
     * @return the next visitor, or {@code null} if the line is empty
     */
    public final Visitor dequeueVisitor() {
        Visitor visitor = waitingLine.poll();
        if (visitor == null) {
            System.out.println(id + " cannot dequeue a visitor because the queue is empty.");
        } else {
            System.out.println(id + " dequeued " + visitor.getName() + " (visitor " + visitor.getId() + ").");
        }
        return visitor;
    }

    /**
     * Prints the waiting line in the order visitors joined.
     */
    public final void printQueue() {
        System.out.println(id + " queue (" + waitingLine.size() + "):");
        Iterator<Visitor> visitors = waitingLine.iterator();
        while (visitors.hasNext()) {
            System.out.println("  " + visitors.next());
        }
    }

    /**
     * Copies the waiting line in arrival order.
     *
     * @return an unmodifiable list of the visitors currently waiting
     */
    public final List<Visitor> getQueueSnapshot() {
        return Collections.unmodifiableList(new ArrayList<>(waitingLine));
    }

    /**
     * Records one admission.
     *
     * @param visitor the visitor admitted, which must not be null
     */
    public final void recordVisit(Visitor visitor) {
        history.add(Objects.requireNonNull(visitor, "Visitor"));
        System.out.println(id + " recorded a visit for " + visitor.getName() + " (visitor "
                + visitor.getId() + ").");
    }

    /**
     * Looks up a visitor ID in the admission history.
     *
     * @param visitor the visitor whose ID to check, which must not be null
     * @return {@code true} if the ID appears in the history
     */
    public final boolean hasServed(Visitor visitor) {
        Objects.requireNonNull(visitor, "Visitor");
        boolean found = history.contains(visitor);
        System.out.println(id + " history contains visitor " + visitor.getId() + ": " + found);
        return found;
    }

    /**
     * Counts all recorded admissions, including repeat visits by the same person.
     *
     * @return the number of history entries
     */
    public final int getVisitCount() {
        return history.size();
    }

    /**
     * Copies the visit history in admission order.
     *
     * @return an unmodifiable list of recorded visits
     */
    public final List<Visitor> getHistorySnapshot() {
        return Collections.unmodifiableList(new ArrayList<>(history));
    }

    /**
     * Copies the visit history and orders it from youngest to oldest.
     *
     * @return an unmodifiable list ordered by age
     */
    public final List<Visitor> getHistoryByAge() {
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
    public final List<Visitor> getHistoryByNameThenId() {
        List<Visitor> sorted = new ArrayList<>(history);
        Collections.sort(sorted, Visitor.BY_NAME_THEN_ID);
        return Collections.unmodifiableList(sorted);
    }

    /**
     * Prints the attraction ID and its total number of admissions.
     */
    public final void printVisitCount() {
        System.out.println(id + " visit total: " + getVisitCount());
    }

    /**
     * Prints the visit history in admission order.
     */
    public final void printHistory() {
        System.out.println(id + " history in admission order:");
        Iterator<Visitor> visitors = getHistorySnapshot().iterator();
        while (visitors.hasNext()) {
            System.out.println("  " + visitors.next());
        }
    }

    /**
     * Prints the visit history from youngest to oldest.
     */
    public final void printHistoryByAge() {
        System.out.println(id + " history by age:");
        Iterator<Visitor> visitors = getHistoryByAge().iterator();
        while (visitors.hasNext()) {
            System.out.println("  " + visitors.next());
        }
    }

    /**
     * Prints the visit history by name, then by ID for matching names.
     */
    public final void printHistoryByNameThenId() {
        System.out.println(id + " history by name and then ID:");
        Iterator<Visitor> visitors = getHistoryByNameThenId().iterator();
        while (visitors.hasNext()) {
            System.out.println("  " + visitors.next());
        }
    }

    /**
     * Counts completed cycles, including shows that ran with an empty audience.
     *
     * @return the number of completed cycles
     */
    public final int getCycleCount() {
        return cycleCount;
    }

    /**
     * Runs one cycle if the attraction's opening rules allow it.
     *
     * @return the number of visitors served, {@code 0} for a completed cycle with no admissions
     *         such as an empty show, or {@code -1} if the cycle was refused
     */
    public final int runCycle() {
        String refusalReason = getCycleRefusalReason();
        if (refusalReason != null) {
            System.out.println(id + " refused to run: " + refusalReason + ".");
            return -1;
        }
        if (cycleCount == Integer.MAX_VALUE) {
            System.out.println(id + " refused to run: cycle count has reached its limit.");
            return -1;
        }

        // Take only as many visitors as there are seats and people waiting.
        int served = Math.min(capacity, waitingLine.size());
        for (int i = 0; i < served; i++) {
            recordVisit(dequeueVisitor());
        }
        cycleCount++;
        System.out.println(id + " completed cycle " + cycleCount + ": served " + served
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

    // Validates the capacity before construction or assignment.
    private static int requireCapacity(int capacity) {
        if (capacity <= 0) {
            throw new IllegalArgumentException("Attraction capacity must be positive.");
        }
        return capacity;
    }
}