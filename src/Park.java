// Park

import java.util.ArrayList;
import java.util.Collections;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Set;
import java.util.concurrent.ExecutorService;

/**
 * Owns attraction registration, canonical visitor profiles, queue changes and park attendance.
 */
public final class Park {
    private final HashMap<String, Attraction> attractions = new HashMap<>();
    private final HashMap<String, Toilet> toilets = new HashMap<>();
    private final HashMap<Integer, Staff> staff = new HashMap<>();
    private final HashMap<Integer, Visitor> visitorProfiles = new HashMap<>();
    private final HashSet<Integer> registeredVisitorIds = new HashSet<>();
    private long totalAdmissions;
    private ExecutorService operatingWorkers;

    /**
     * Creates a park with no attractions and zero admissions.
     */
    public Park() {
    }

    /**
     * Registers an attraction and includes its past visits in the park total.
     *
     * @param attraction the attraction to register, which must not be null
     * @return whether the attraction could be registered with compatible staff and visitor profiles
     */
    public synchronized boolean registerAttraction(Attraction attraction) {
        return registerAttraction(attraction, true);
    }

    synchronized boolean registerAttraction(Attraction attraction, boolean announce) {
        Objects.requireNonNull(attraction, "Attraction");
        String id = attraction.getId();
        if (attractions.containsKey(id) || toilets.containsKey(id)) {
            System.out.println("[REFUSED] Registration refused: duplicate facility ID " + id + ".");
            return false;
        }
        synchronized (attraction) {
            if (attraction.getPark() != null) {
                System.out.println("[REFUSED] Registration refused: " + id + " already belongs to a park.");
                return false;
            }
            Staff operator = attraction.getOperator();
            if (operator != null) {
                operator = resolveOperator(id, operator);
                if (operator == null) {
                    return false;
                }
            }
            List<Visitor> queue = new ArrayList<>();
            for (Visitor visitor : attraction.getQueueSnapshot()) {
                Visitor profile = activeVisitor(visitor.getId());
                if (profile == null || !profile.sameProfile(visitor)) {
                    System.out.println("[REFUSED] Registration refused for " + id + ": queued visitor " + visitor.getId()
                            + " must match a registered visitor profile.");
                    return false;
                }
                queue.add(profile);
            }
            Map<Integer, Visitor> newProfiles = new HashMap<>();
            List<Visitor> visits = new ArrayList<>();
            for (Visitor visitor : attraction.getHistorySnapshot()) {
                Visitor profile = visitorProfiles.get(visitor.getId());
                if (profile == null) {
                    profile = newProfiles.putIfAbsent(visitor.getId(), visitor);
                    if (profile == null) {
                        profile = visitor;
                    }
                }
                if (!profile.sameProfile(visitor)) {
                    System.out.println("[REFUSED] Registration refused for " + id + ": conflicting profile for visitor "
                            + visitor.getId() + " in history.");
                    return false;
                }
                visits.add(profile);
            }
            for (Visitor profile : newProfiles.values()) {
                profile.lockMeasurements();
                visitorProfiles.put(profile.getId(), profile);
            }
            if (operator != null) {
                staff.putIfAbsent(operator.getId(), operator);
            }
            attraction.attachToPark(this, operator, queue, visits);
            attractions.put(id, attraction);
            totalAdmissions += visits.size();
        }
        if (announce) {
            System.out.println("[CREATE] Registered " + id + " (" + attraction.getName() + ").");
        }
        return true;
    }

    /**
     * Registers a non-attraction facility under its own ID.
     *
     * @param toilet the facility to register
     * @return whether the ID was available
     */
    public synchronized boolean registerToilet(Toilet toilet) {
        return registerToilet(toilet, true);
    }

    synchronized boolean registerToilet(Toilet toilet, boolean announce) {
        String id = Objects.requireNonNull(toilet, "Toilet").getId();
        if (attractions.containsKey(id) || toilets.putIfAbsent(id, toilet) != null) {
            System.out.println("[REFUSED] Registration refused: duplicate facility ID " + id + ".");
            return false;
        }
        if (announce) {
            System.out.println("[CREATE] Registered " + id + " (" + toilet.getName() + ").");
        }
        return true;
    }

    /**
     * Registers a staff member for operating and inspection assignments.
     *
     * @param employee the staff profile
     * @return whether the staff ID was available
     */
    public synchronized boolean registerStaff(Staff employee) {
        int id = Objects.requireNonNull(employee, "Staff").getId();
        if (staff.putIfAbsent(id, employee) != null) {
            System.out.println("[REFUSED] Staff " + id + " is already registered.");
            return false;
        }
        System.out.println("[CREATE] " + employee);
        return true;
    }

    /**
     * Finds a staff member in the park roster.
     *
     * @param staffId the numeric staff ID
     * @return the staff member, or {@code null} if unknown
     */
    public synchronized Staff findStaff(int staffId) {
        return staff.get(staffId);
    }

    // Resolve direct assignments to a registered attraction while holding the park lock.
    synchronized void assignOperator(Attraction attraction, Staff candidate) {
        Staff operator = resolveOperator(attraction.getId(), candidate);
        if (operator != null) {
            staff.putIfAbsent(operator.getId(), operator);
            attraction.updateOperator(operator);
        }
    }

    private Staff resolveOperator(String attractionId, Staff candidate) {
        Staff registered = staff.get(candidate.getId());
        if (registered == null) {
            return candidate;
        }
        if (registered == candidate || registered.sameProfile(candidate)) {
            return registered;
        }
        System.out.println("[REFUSED] " + attractionId + ": conflicting staff details for ID "
                + candidate.getId() + ".");
        return null;
    }

    /**
     * Finds a toilet by facility ID.
     *
     * @param id the facility ID
     * @return the toilet, or {@code null} if unknown
     */
    public synchronized Toilet findToilet(String id) {
        return toilets.get(id);
    }

    synchronized Map<Integer, Staff> getStaffProfiles() {
        return new HashMap<>(staff);
    }

    synchronized Map<String, Toilet> getToilets() {
        return new HashMap<>(toilets);
    }

    // The loader calls this on a new park with a roster validated by ID.
    synchronized void restoreStaffRegistry(Map<Integer, Staff> profiles) {
        staff.putAll(profiles);
    }

    /**
     * Registers a new visitor or reactivates an archived visitor whose profile matches.
     *
     * @param visitor the visitor profile supplied at registration
     * @return whether a registration was added
     */
    public synchronized boolean registerVisitor(Visitor visitor) {
        Objects.requireNonNull(visitor, "Visitor");
        int id = visitor.getId();
        Visitor previous = visitorProfiles.get(id);
        if (previous != null) {
            if (!previous.sameProfile(visitor)) {
                System.out.println("[REFUSED] Registration refused for visitor " + id + ": conflicting profile.");
                return false;
            }
            return reregisterVisitor(id);
        }
        visitor.lockMeasurements();
        visitorProfiles.put(id, visitor);
        registeredVisitorIds.add(id);
        System.out.println("[CREATE] Registered visitor " + id + " (" + visitor.getName() + ").");
        return true;
    }

    /**
     * Reactivates the existing visitor profile by ID.
     *
     * @param visitorId the archived visitor ID
     * @return whether the visitor was reactivated
     */
    public synchronized boolean reregisterVisitor(int visitorId) {
        if (!visitorProfiles.containsKey(visitorId)) {
            System.out.println("[REFUSED] Registration refused for visitor " + visitorId + ": no archived profile.");
            return false;
        }
        if (!registeredVisitorIds.add(visitorId)) {
            System.out.println("[REFUSED] Registration refused for visitor " + visitorId + ": already registered.");
            return false;
        }
        System.out.println("[UPDATE] Re-registered visitor " + visitorId + ".");
        return true;
    }

    /**
     * Finds a currently registered visitor by ID.
     *
     * @param visitorId the visitor ID
     * @return the canonical active visitor, or {@code null} if inactive or unknown
     */
    public synchronized Visitor findVisitor(int visitorId) {
        return activeVisitor(visitorId);
    }

    /**
     * Finds the visitor profile even after the visitor deregisters.
     *
     * @param visitorId the numeric visitor ID
     * @return the archived profile, or {@code null} if unknown
     */
    public synchronized Visitor findVisitorProfile(int visitorId) {
        return visitorProfiles.get(visitorId);
    }

    /**
     * Changes the name on an active visitor's profile.
     *
     * @param visitorId the registered visitor ID
     * @param name the new nonblank name
     * @return whether the name was updated
     */
    public synchronized boolean updateVisitorName(int visitorId, String name) {
        Visitor visitor = activeVisitor(visitorId);
        if (visitor == null) {
            System.out.println("[REFUSED] Name update refused for visitor " + visitorId + ": visitor is not registered.");
            return false;
        }
        visitor.setName(name);
        return true;
    }

    /**
     * Changes the ticket on an active visitor's profile.
     *
     * @param visitorId the registered visitor ID
     * @param ticketType the new nonblank ticket type
     * @return whether the ticket was updated
     */
    public synchronized boolean updateVisitorTicket(int visitorId, String ticketType) {
        Visitor visitor = activeVisitor(visitorId);
        if (visitor == null) {
            System.out.println("[REFUSED] Ticket update refused for visitor " + visitorId + ": visitor is not registered.");
            return false;
        }
        visitor.setTicketType(ticketType);
        return true;
    }

    /**
     * Deactivates a visitor who has left every queue while keeping the profile and admissions.
     *
     * @param visitorId the registered visitor ID
     * @return whether the visitor was deactivated
     */
    public synchronized boolean unregisterVisitor(int visitorId) {
        Visitor visitor = activeVisitor(visitorId);
        if (visitor == null) {
            System.out.println("[REFUSED] Deregistration refused for visitor " + visitorId + ": visitor is not registered.");
            return false;
        }
        if (hasOperatingWorkers()) {
            System.out.println("[REFUSED] Deregistration refused for visitor " + visitorId + ": park workers are active.");
            return false;
        }
        for (Attraction attraction : getAttractions()) {
            if (attraction.isWaiting(visitor)) {
                System.out.println("[REFUSED] Deregistration refused for visitor " + visitorId
                        + ": still waiting at " + attraction.getId() + ".");
                return false;
            }
        }
        registeredVisitorIds.remove(visitorId);
        System.out.println("[UPDATE] Deregistered visitor " + visitorId + ".");
        return true;
    }

    private Visitor activeVisitor(int visitorId) {
        return registeredVisitorIds.contains(visitorId) ? visitorProfiles.get(visitorId) : null;
    }

    /**
     * Screens a registered visitor for a registered attraction and appends the canonical profile.
     *
     * @param attractionId the destination attraction
     * @param visitorId the registered visitor ID
     * @return whether the visitor joined the queue
     */
    public synchronized boolean enqueueVisitor(String attractionId, int visitorId) {
        Attraction attraction = attractions.get(attractionId);
        Visitor visitor = activeVisitor(visitorId);
        if (attraction == null || visitor == null || hasOperatingWorkers()) {
            String reason = attraction == null ? "unknown attraction"
                    : visitor == null ? "visitor is not registered" : "park workers are active";
            System.out.println("[REFUSED] " + attractionId + " refused to queue visitor " + visitorId + ": " + reason + ".");
            return false;
        }
        return attraction.screenAndQueue(visitor);
    }

    /**
     * Cancels the visitor's first matching queue entry if confirmed.
     *
     * @param attractionId the attraction holding the queue
     * @param visitorId the visitor ID
     * @param confirmed whether the visitor confirmed cancellation
     * @return whether the queue entry was removed
     */
    public synchronized boolean cancelQueue(String attractionId, int visitorId, boolean confirmed) {
        Attraction attraction = attractions.get(attractionId);
        if (attraction == null || hasOperatingWorkers()) {
            String reason = attraction == null ? "unknown attraction" : "park workers are active";
            System.out.println("[REFUSED] " + attractionId + " refused to cancel for visitor " + visitorId + ": " + reason + ".");
            return false;
        }
        return attraction.cancelQueueEntry(visitorId, confirmed);
    }

    /**
     * Moves a registered visitor to another attraction's queue after checking the destination and confirmation.
     *
     * @param sourceId the current attraction
     * @param targetId the destination attraction
     * @param visitorId the registered visitor ID
     * @param confirmed whether the visitor confirmed the transfer
     * @return whether the visitor moved to the destination's queue tail
     */
    public synchronized boolean transferVisitor(String sourceId, String targetId, int visitorId, boolean confirmed) {
        Attraction source = attractions.get(sourceId);
        Attraction target = attractions.get(targetId);
        Visitor visitor = activeVisitor(visitorId);
        String refusal = transferRefusal(source, target, visitor, confirmed);
        String operation = "Transfer for visitor " + visitorId + " from " + sourceId + " to " + targetId;
        if (refusal != null) {
            System.out.println("[REFUSED] " + operation + " refused: " + refusal + ".");
            return false;
        }
        synchronized (source) {
            synchronized (target) {
                source.removeQueueEntry(visitorId);
                target.appendToQueue(visitor);
            }
        }
        System.out.println("[UPDATE] " + operation + " completed.");
        return true;
    }

    private String transferRefusal(Attraction source, Attraction target, Visitor visitor, boolean confirmed) {
        if (source == null || target == null || source == target) {
            return "two different attractions in this park are required";
        }
        if (hasOperatingWorkers()) {
            return "park workers are active";
        }
        if (visitor == null) {
            return "visitor is not registered";
        }
        if (!source.isWaiting(visitor)) {
            return "visitor is not waiting at the source";
        }
        if (target.isWaiting(visitor)) {
            return "visitor is already waiting at the destination";
        }
        if (!confirmed) {
            return "visitor declined";
        }
        return target.getQueueRefusalReason(visitor);
    }

    synchronized Visitor dequeueVisitor(Attraction attraction) {
        if (hasOperatingWorkers()) {
            System.out.println("[REFUSED] " + attraction.getId() + " refused to dequeue: park workers are active.");
            return null;
        }
        return attraction.pollQueue();
    }

    synchronized int runCycle(Attraction attraction) {
        if (hasOperatingWorkers()) {
            System.out.println("[REFUSED] " + attraction.getId() + " refused to run manually: park workers are active.");
            return -1;
        }
        return attraction.runWorkerCycle();
    }

    synchronized void recordVisit(Attraction attraction, int visitorId) {
        Visitor visitor = activeVisitor(visitorId);
        if (visitor == null || hasOperatingWorkers()) {
            String reason = visitor == null ? "visitor is not registered" : "park workers are active";
            System.out.println("[REFUSED] " + attraction.getId() + " refused to record visitor " + visitorId + ": " + reason + ".");
            return;
        }
        attraction.addVisit(visitor);
        recordAdmissions(1);
    }

    synchronized void recordAdmissions(int count) {
        totalAdmissions += count;
    }

    synchronized Map<Integer, Visitor> getVisitorProfiles() {
        return new HashMap<>(visitorProfiles);
    }

    synchronized Set<Integer> getRegisteredVisitorIds() {
        return new HashSet<>(registeredVisitorIds);
    }

    // Called on a new park with validated IDs and profiles from the same backup.
    synchronized void restoreVisitorRegistry(Map<Integer, Visitor> profiles, Set<Integer> registeredIds) {
        for (Visitor visitor : profiles.values()) {
            visitor.lockMeasurements();
        }
        visitorProfiles.putAll(profiles);
        registeredVisitorIds.addAll(registeredIds);
    }

    /**
     * Gets the cumulative number of admissions across the park. Repeat visits by the same
     * visitor count each time.
     *
     * @return the total number of admissions recorded so far
     */
    public synchronized long getTotalAdmissions() {
        return totalAdmissions;
    }

    /**
     * Looks up an attraction by its registered ID.
     *
     * @param id the attraction ID to look up
     * @return the matching attraction, or {@code null} if the ID is unknown
     */
    public synchronized Attraction findAttraction(String id) {
        return attractions.get(id);
    }

    /**
     * Copies the list of registered attractions in ID order.
     *
     * @return an unmodifiable list of registered attractions
     */
    public synchronized List<Attraction> getAttractions() {
        List<String> ids = new ArrayList<>(attractions.keySet());
        Collections.sort(ids);
        List<Attraction> snapshot = new ArrayList<>();
        for (String id : ids) {
            snapshot.add(attractions.get(id));
        }
        return Collections.unmodifiableList(snapshot);
    }

    /**
     * Counts the admissions at each attraction, including repeat visits.
     *
     * @return a new map from attraction IDs to their recorded admission counts
     */
    public synchronized Map<String, Integer> getServiceCounts() {
        Map<String, Integer> counts = new HashMap<>();
        for (Attraction attraction : getAttractions()) {
            counts.put(attraction.getId(), attraction.getVisitCount());
        }
        return counts;
    }

    /**
     * Counts each visitor ID once across all attraction histories.
     *
     * @return the number of distinct visitors served
     */
    public synchronized int countDistinctVisitors() {
        // The set uses Visitor.equals and Visitor.hashCode, both based on the permanent ID.
        Set<Visitor> visitors = new HashSet<>();
        for (Attraction attraction : attractions.values()) {
            visitors.addAll(attraction.getHistorySnapshot());
        }
        return visitors.size();
    }

    // Check if the last pool is still running. Call this with the park locked.
    boolean hasOperatingWorkers() {
        return operatingWorkers != null && !operatingWorkers.isTerminated();
    }

    // Remember the pool for later runs and backups. Call this with the park locked.
    void trackOperatingWorkers(ExecutorService workers) {
        operatingWorkers = workers;
    }
}