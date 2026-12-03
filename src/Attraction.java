// Attraction

import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.Collections;
import java.util.Iterator;
import java.util.List;
import java.util.Objects;
import java.util.Queue;

/**
 * Provides the shared facility, staffing and waiting-line logic for park attractions.
 */
public abstract class Attraction {
    private final String id;
    private String name;
    private int capacity;
    private Staff operator;
    private final Queue<Visitor> waitingLine = new ArrayDeque<>();

    /**
     * Creates an attraction with an empty queue.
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

    // Validates the capacity before construction or assignment.
    private static int requireCapacity(int capacity) {
        if (capacity <= 0) {
            throw new IllegalArgumentException("Attraction capacity must be positive.");
        }
        return capacity;
    }
}