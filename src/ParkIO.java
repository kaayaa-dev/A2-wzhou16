// ParkIO

import java.io.BufferedReader;
import java.io.BufferedWriter;
import java.io.File;
import java.io.FileReader;
import java.io.FileWriter;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.LinkOption;
import java.util.ArrayList;
import java.util.Collections;
import java.util.HashMap;
import java.util.HashSet;
import java.util.Iterator;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Set;

/**
 * Saves and restores the park using a versioned text file.
 */
public final class ParkIO {
    private static final String HEADER = "PARK\t3";
    private static final String LEGACY_HEADER = "PARK\t2";

    // Prevents construction of this class of file operations.
    private ParkIO() {
    }

    /**
     * Writes the visitor archive, active registrations, staff roster, facilities and their progress.
     *
     * @param park the park to save
     * @param file the destination file
     * @return {@code true} if saved, or {@code false} if park workers are still active, the data
     *         cannot be saved, or writing fails
     */
    public static boolean save(Park park, File file) {
        Objects.requireNonNull(park, "Park");
        synchronized (park) {
            if (park.hasOperatingWorkers()) {
                System.out.println("[REFUSED] Backup failed: previous park workers have not terminated.");
                return false;
            }
            return writeBackup(park, file);
        }
    }

    // Close the new file before moving the old save aside.
    private static synchronized boolean writeBackup(Park park, File file) {
        File destination = file.getAbsoluteFile();
        File previous = new File(destination.getPath() + ".bak");
        File temp = null;
        try {
            if (destination.isDirectory()) {
                throw new IOException("The backup destination is a directory.");
            }
            temp = File.createTempFile("park-backup-", ".tmp", destination.getParentFile());
            writePark(temp, park);

            boolean hasPrevious = Files.exists(destination.toPath(), LinkOption.NOFOLLOW_LINKS);
            if (hasPrevious) {
                if (Files.exists(previous.toPath(), LinkOption.NOFOLLOW_LINKS)) {
                    throw new IOException("The backup path is already in use: " + previous + ".");
                }
                if (!destination.renameTo(previous)) {
                    throw new IOException("Could not move the current save to " + previous + ".");
                }
            }
            if (!temp.renameTo(destination)) {
                if (hasPrevious) {
                    if (Files.exists(destination.toPath(), LinkOption.NOFOLLOW_LINKS)
                            || !previous.renameTo(destination)) {
                        throw new IOException("Could not install the new save or restore the previous save."
                                + " The previous save is still at " + previous + ".");
                    }
                    throw new IOException("Could not install the new save. The previous save was restored.");
                }
                throw new IOException("Could not install the new save.");
            }
            temp = null;
            if (hasPrevious && !previous.delete()) {
                System.out.println("[REFUSED] Could not remove the previous save at " + previous + ".");
            }
            System.out.println("[UPDATE] Saved park to " + destination + ".");
            return true;
        } catch (IOException | IllegalArgumentException e) {
            System.out.println("[REFUSED] Backup failed for " + file + ": " + e.getMessage());
            return false;
        } finally {
            if (temp != null && temp.exists() && !temp.delete()) {
                System.out.println("[REFUSED] Could not clean up the temporary backup at " + temp + ".");
            }
        }
    }

    /**
     * Restores a backup into a new park. Reports and skips independent bad rows and queue entries
     * with invalid or unknown visitor IDs. Keeps the first occurrence of each queued visitor.
     * Malformed or unresolved visitor IDs in history prevent recovery.
     * Also reads version 2 using default measurements and inferring active IDs from waiting lines.
     *
     * @param file the backup file to read
     * @return a new park, or {@code null} if the file cannot be read or contains invalid required data
     */
    public static Park load(File file) {
        if (!file.exists()) {
            System.out.println("[REFUSED] Restore failed: backup file is missing: " + file + ".");
            return null;
        }
        LoadData data;
        try (BufferedReader reader = new BufferedReader(new FileReader(file))) {
            String header = reader.readLine();
            if (!HEADER.equals(header) && !LEGACY_HEADER.equals(header)) {
                System.out.println("[REFUSED] Restore failed at line 1 in " + file
                        + ": missing or unsupported park file header. Expected PARK 2 or PARK 3.");
                return null;
            }
            data = new LoadData(LEGACY_HEADER.equals(header), file.getName());
            String line;
            int lineNumber = 1;
            while ((line = reader.readLine()) != null) {
                lineNumber++;
                parseLine(line, lineNumber, data);
            }
        } catch (IOException e) {
            System.out.println("[REFUSED] Restore failed: could not read " + file + ": " + e.getMessage());
            return null;
        }

        // Check the saved IDs after reading all the rows.
        validateReferences(data);
        for (int lineNumber : sortedNumericKeys(data.diagnostics)) {
            for (String diagnostic : data.diagnostics.get(lineNumber)) {
                System.out.println(diagnostic);
            }
        }
        if (data.hasErrors) {
            return null;
        }

        Park restored;
        try {
            restored = buildPark(data);
        } catch (IllegalStateException | IllegalArgumentException e) {
            System.out.println("[REFUSED] Restore failed for " + file + ": " + e.getMessage());
            return null;
        }
        if (data.skippedQueueEntries > 0) {
            String entryLabel = data.skippedQueueEntries == 1 ? "queue entry" : "queue entries";
            System.out.println("[CHECK] Partially restored park from " + file + " with " + data.skippedQueueEntries
                    + " " + entryLabel + " skipped. See warnings above.");
        } else if (data.warningCount == 0) {
            System.out.println("[CHECK] Restored park from " + file + ".");
        } else {
            System.out.println("[CHECK] Restored park from " + file + " with " + data.warningCount
                    + " warning(s) for skipped records.");
        }
        return restored;
    }

    // Writes one definition per ID followed by each attraction's ordered references.
    private static void writePark(File file, Park park) throws IOException {
        List<Attraction> attractions = park.getAttractions();
        Map<Integer, Staff> staff = park.getStaffProfiles();
        Map<String, Staff> operators = new HashMap<>();
        Map<Integer, Visitor> visitors = park.getVisitorProfiles();
        for (Attraction attraction : attractions) {
            if (!(attraction instanceof Ride) && !(attraction instanceof Show)) {
                throw new IllegalArgumentException("Unsupported attraction type for ID " + attraction.getId() + ".");
            }
            Staff operator = attraction.getOperator();
            if (operator != null) {
                operators.put(attraction.getId(), operator);
                Staff previous = staff.get(operator.getId());
                if (previous == null) {
                    staff.put(operator.getId(), operator);
                } else if (!sameProfile(previous, operator, previous.getRole(), operator.getRole())) {
                    throw new IllegalArgumentException("Conflicting staff details for ID " + operator.getId() + ".");
                }
            }
        }

        try (BufferedWriter writer = new BufferedWriter(new FileWriter(file))) {
            writer.write(HEADER);
            writer.newLine();
            for (int id : sortedNumericKeys(staff)) {
                Staff employee = staff.get(id);
                writeRow(writer, new String[]{"STAFF", Integer.toString(employee.getId()), employee.getName(),
                        Integer.toString(employee.getAge()), employee.getRole()});
            }
            for (int id : sortedNumericKeys(visitors)) {
                Visitor visitor = visitors.get(id);
                writeRow(writer, new String[]{"VISITOR", Integer.toString(visitor.getId()), visitor.getName(),
                        Integer.toString(visitor.getAge()), visitor.getTicketType(),
                        Integer.toString(visitor.getHeightCm()), Boolean.toString(visitor.hasHealthWarning())});
            }
            List<Integer> registeredIds = new ArrayList<>(park.getRegisteredVisitorIds());
            Collections.sort(registeredIds);
            for (int id : registeredIds) {
                writeRow(writer, new String[]{"REGISTERED", Integer.toString(id)});
            }
            for (Attraction attraction : attractions) {
                writeAttraction(writer, attraction, operators.get(attraction.getId()));
            }
            Map<String, Toilet> toilets = park.getToilets();
            List<String> toiletIds = new ArrayList<>(toilets.keySet());
            Collections.sort(toiletIds);
            for (String id : toiletIds) {
                Toilet toilet = toilets.get(id);
                synchronized (toilet) {
                    writeRow(writer, new String[]{"TOILET", toilet.getId(), toilet.getName(),
                            Boolean.toString(toilet.isUnderInspection()), Boolean.toString(toilet.isSuspended()),
                            toilet.getLastInspectionResult()});
                }
            }
        }
    }

    private static void writeAttraction(BufferedWriter writer, Attraction attraction, Staff operator) throws IOException {
        synchronized (attraction) {
            String type = "SHOW";
            String underInspection = "";
            String lastInspectionResult = "";
            String suspended = "";
            String minimumAge = "";
            String maximumAge = "";
            String minimumHeight = "";
            if (attraction instanceof Ride) {
                Ride ride = (Ride) attraction;
                type = "RIDE";
                underInspection = Boolean.toString(ride.isUnderInspection());
                lastInspectionResult = ride.getLastInspectionResult();
                suspended = Boolean.toString(ride.isSuspended());
                minimumAge = Integer.toString(ride.getMinimumAge());
                maximumAge = Integer.toString(ride.getMaximumAge());
                minimumHeight = Integer.toString(ride.getMinimumHeightCm());
            }
            String operatorId = operator == null ? "" : Integer.toString(operator.getId());
            writeRow(writer, new String[]{"ATTRACTION", type, attraction.getId(), attraction.getName(),
                    Integer.toString(attraction.getCapacity()), Integer.toString(attraction.getCycleCount()),
                    operatorId, underInspection, lastInspectionResult, suspended, minimumAge, maximumAge, minimumHeight});
            writeVisitorList(writer, "QUEUE", attraction.getId(), attraction.getQueueSnapshot());
            writeVisitorList(writer, "HISTORY", attraction.getId(), attraction.getHistorySnapshot());
        }
    }

    // Gets numeric map keys in ascending order for repeatable file and diagnostic output.
    private static List<Integer> sortedNumericKeys(Map<Integer, ?> map) {
        List<Integer> keys = new ArrayList<>(map.keySet());
        Collections.sort(keys);
        return keys;
    }

    // Checks whether two definitions of one ID can be represented by one record.
    private static boolean sameProfile(Person first, Person second, String firstDetail, String secondDetail) {
        return first.getAge() == second.getAge() && first.getName().equals(second.getName())
                && firstDetail.equals(secondDetail);
    }

    // Write the visitor IDs in queue or history order.
    private static void writeVisitorList(BufferedWriter writer, String kind, String id, List<Visitor> visitors)
            throws IOException {
        writer.write(kind);
        writer.write('\t');
        writer.write(escape(id));
        writer.write('\t');
        boolean first = true;
        for (Visitor visitor : visitors) {
            if (!first) {
                writer.write(',');
            }
            writer.write(Integer.toString(visitor.getId()));
            first = false;
        }
        writer.newLine();
    }

    // Writes one tab-delimited record, escaping control characters within each field.
    private static void writeRow(BufferedWriter writer, String[] fields) throws IOException {
        for (int i = 0; i < fields.length; i++) {
            if (i > 0) {
                writer.write('\t');
            }
            writer.write(escape(fields[i]));
        }
        writer.newLine();
    }

    // Keep tabs, newlines and backslashes inside their fields.
    private static String escape(String field) {
        return field.replace("\\", "\\\\").replace("\t", "\\t").replace("\n", "\\n").replace("\r", "\\r");
    }

    // Parses a line while leaving later lines available if this one is malformed.
    private static void parseLine(String line, int lineNumber, LoadData data) {
        // Keep trailing empty fields so unassigned operators and empty queues survive the round trip.
        String[] fields = line.split("\t", -1);
        String kind = fields[0];
        boolean required = kind.equals("ATTRACTION") || kind.equals("QUEUE") || kind.equals("HISTORY")
                || (!data.legacy && (kind.equals("REGISTERED") || kind.equals("TOILET")));
        try {
            for (int i = 1; i < fields.length; i++) {
                fields[i] = unescape(fields[i]);
            }
            switch (kind) {
                case "STAFF":
                    requireFieldCount(fields, 5);
                    int employeeId = parseInteger(fields[1], "staff ID", 1);
                    Staff employee = new Staff(employeeId, fields[2], parseInteger(fields[3], "age", 0), fields[4]);
                    if (data.staff.containsKey(employeeId)) {
                        data.report(lineNumber, "duplicate staff ID " + employeeId, true);
                    } else {
                        data.staff.put(employeeId, employee);
                    }
                    break;
                case "VISITOR":
                    requireFieldCount(fields, data.legacy ? 5 : 7);
                    int visitorId = parseInteger(fields[1], "visitor ID", 1);
                    int height = data.legacy ? Visitor.DEFAULT_HEIGHT_CM : parseInteger(fields[5], "height", 1);
                    boolean healthWarning = !data.legacy && parseBoolean(fields[6], "health declaration");
                    Visitor visitor = new Visitor(visitorId, fields[2], parseInteger(fields[3], "age", 0),
                            fields[4], height, healthWarning);
                    if (data.visitors.containsKey(visitorId)) {
                        data.report(lineNumber, "duplicate visitor ID " + visitorId, true);
                    } else {
                        data.visitors.put(visitorId, visitor);
                    }
                    break;
                case "REGISTERED":
                    if (data.legacy) {
                        throw new IllegalArgumentException("REGISTERED requires PARK 3");
                    }
                    requireFieldCount(fields, 2);
                    int registeredId = parseInteger(fields[1], "registered visitor ID", 1);
                    if (data.registrations.putIfAbsent(registeredId, lineNumber) != null) {
                        data.report(lineNumber, "duplicate registration for visitor ID " + registeredId, true);
                    }
                    break;
                case "ATTRACTION":
                    parseAttraction(fields, lineNumber, data);
                    break;
                case "TOILET":
                    parseToilet(fields, lineNumber, data);
                    break;
                case "QUEUE":
                    parseVisitorList(fields, lineNumber, data.queues, data);
                    break;
                case "HISTORY":
                    parseVisitorList(fields, lineNumber, data.histories, data);
                    break;
                default:
                    throw new IllegalArgumentException("unrecognised record type '" + kind + "'");
            }
        } catch (IllegalArgumentException e) {
            data.report(lineNumber, e.getMessage(), required);
        }
    }

    private static void parseAttraction(String[] fields, int lineNumber, LoadData data) {
        requireFieldCount(fields, data.legacy ? 9 : 13);
        String id = Person.requireText(fields[2], "Attraction ID");
        String name = Person.requireText(fields[3], "Attraction name");
        int capacity = parseInteger(fields[4], "capacity", 1);
        int cycles = parseInteger(fields[5], "cycle count", 0);
        Integer operatorId = fields[6].isEmpty() ? null : parseInteger(fields[6], "operator ID", 1);
        Attraction attraction;
        switch (fields[1]) {
            case "RIDE":
                boolean underInspection = parseBoolean(fields[7], "ride inspection status");
                String lastResult = Person.requireText(fields[8], "Last inspection result");
                boolean suspended = !data.legacy && parseBoolean(fields[9], "ride suspension status");
                int minimumAge = data.legacy ? 0 : parseInteger(fields[10], "minimum age", 0);
                int maximumAge = data.legacy ? Person.MAX_AGE : parseInteger(fields[11], "maximum age", 0);
                int minimumHeight = data.legacy ? 1 : parseInteger(fields[12], "minimum height", 1);
                Ride ride = new Ride(id, name, capacity, minimumAge, maximumAge, minimumHeight);
                ride.restoreInspection(underInspection, suspended, lastResult);
                attraction = ride;
                break;
            case "SHOW":
                for (int i = 7; i < fields.length; i++) {
                    if (!fields[i].isEmpty()) {
                        throw new IllegalArgumentException("shows must have empty inspection and eligibility fields");
                    }
                }
                attraction = new Show(id, name, capacity);
                break;
            default:
                throw new IllegalArgumentException("unknown attraction type '" + fields[1] + "'");
        }
        AttractionEntry entry = new AttractionEntry(lineNumber, attraction, cycles, operatorId);
        if (data.toilets.containsKey(id) || data.attractions.putIfAbsent(id, entry) != null) {
            data.report(lineNumber, "duplicate facility ID " + id, true);
        }
    }

    private static void parseToilet(String[] fields, int lineNumber, LoadData data) {
        if (data.legacy) {
            throw new IllegalArgumentException("TOILET requires PARK 3");
        }
        requireFieldCount(fields, 6);
        Toilet toilet = new Toilet(fields[1], fields[2]);
        toilet.restoreInspection(parseBoolean(fields[3], "toilet inspection status"),
                parseBoolean(fields[4], "toilet suspension status"), fields[5]);
        String id = toilet.getId();
        if (data.attractions.containsKey(id) || data.toilets.putIfAbsent(id, toilet) != null) {
            data.report(lineNumber, "duplicate facility ID " + id, true);
        }
    }

    private static boolean parseBoolean(String value, String field) {
        if (!value.equals("true") && !value.equals("false")) {
            throw new IllegalArgumentException(field + " must be true or false, found '" + value + "'");
        }
        return Boolean.parseBoolean(value);
    }

    // Checks a record's number of tab-delimited fields.
    private static void requireFieldCount(String[] fields, int expected) {
        if (fields.length != expected) {
            throw new IllegalArgumentException(fields[0] + " expects " + expected + " fields, found " + fields.length);
        }
    }

    // Decodes the escape sequences used within text fields.
    private static String unescape(String field) {
        if (!field.contains("\\")) {
            return field;
        }
        String decoded = "";
        for (int i = 0; i < field.length(); i++) {
            char character = field.charAt(i);
            if (character != '\\') {
                decoded += character;
                continue;
            }
            i++;
            if (i == field.length()) {
                throw new IllegalArgumentException("unfinished escape at end of field");
            }
            switch (field.charAt(i)) {
                case '\\':
                    decoded += '\\';
                    break;
                case 't':
                    decoded += '\t';
                    break;
                case 'n':
                    decoded += '\n';
                    break;
                case 'r':
                    decoded += '\r';
                    break;
                default:
                    throw new IllegalArgumentException("unknown escape in field: \\" + field.charAt(i));
            }
        }
        return decoded;
    }

    // Reads a decimal integer within the allowed range for a field.
    private static int parseInteger(String value, String field, int minimum) {
        int parsed;
        try {
            parsed = Integer.parseInt(value);
        } catch (NumberFormatException e) {
            throw new IllegalArgumentException(field + " must be an integer, found '" + value + "'");
        }
        if (parsed < minimum) {
            throw new IllegalArgumentException(field + " must be at least " + minimum);
        }
        return parsed;
    }

    // Parses the ordered visitor references, skipping invalid IDs only in queues.
    private static void parseVisitorList(String[] fields, int lineNumber, Map<String, VisitorIds> lists, LoadData data) {
        requireFieldCount(fields, 3);
        String attractionId = Person.requireText(fields[1], "Attraction ID");
        boolean isQueue = fields[0].equals("QUEUE");
        List<Integer> ids = new ArrayList<>();
        if (!fields[2].isEmpty()) {
            for (String id : fields[2].split(",", -1)) {
                try {
                    ids.add(parseInteger(id, "visitor ID", 1));
                } catch (IllegalArgumentException e) {
                    if (!isQueue) {
                        throw e;
                    }
                    data.skipQueueEntry(lineNumber, "QUEUE for " + attractionId + " has invalid visitor ID '" + id + "'");
                }
            }
        }
        if (lists.containsKey(attractionId)) {
            data.report(lineNumber, "duplicate " + fields[0] + " record for " + attractionId, true);
        } else {
            lists.put(attractionId, new VisitorIds(lineNumber, ids));
        }
    }

    // Checks operator and visitor references once all definitions are available.
    private static void validateReferences(LoadData data) {
        for (Map.Entry<Integer, Integer> entry : data.registrations.entrySet()) {
            if (!data.visitors.containsKey(entry.getKey())) {
                data.report(entry.getValue(), "registration references unknown visitor ID " + entry.getKey(), true);
            }
        }
        for (Map.Entry<String, AttractionEntry> item : data.attractions.entrySet()) {
            String id = item.getKey();
            AttractionEntry attraction = item.getValue();
            if (attraction.operatorId != null && !data.staff.containsKey(attraction.operatorId)) {
                data.report(attraction.line, "unknown operator ID " + attraction.operatorId + " for " + id, true);
            }
            if (!data.queues.containsKey(id)) {
                data.report(attraction.line, "missing QUEUE record for " + id, true);
            }
            if (!data.histories.containsKey(id)) {
                data.report(attraction.line, "missing HISTORY record for " + id, true);
            }
        }
        validateVisitorLists(data, data.queues, "QUEUE");
        validateVisitorLists(data, data.histories, "HISTORY");
    }

    // Checks each ordered list's attraction and visitor references.
    private static void validateVisitorLists(LoadData data, Map<String, VisitorIds> lists, String kind) {
        boolean isQueue = kind.equals("QUEUE");
        for (Map.Entry<String, VisitorIds> item : lists.entrySet()) {
            String id = item.getKey();
            VisitorIds list = item.getValue();
            if (!data.attractions.containsKey(id)) {
                data.report(list.line, kind + " references unknown attraction ID " + id, true);
            }
            Set<Integer> queued = new HashSet<>();
            Iterator<Integer> ids = list.ids.iterator();
            while (ids.hasNext()) {
                int visitorId = ids.next();
                if (!data.visitors.containsKey(visitorId)) {
                    String problem = kind + " for " + id + " references unknown visitor ID " + visitorId;
                    if (isQueue) {
                        data.skipQueueEntry(list.line, problem);
                        ids.remove();
                    } else {
                        data.report(list.line, problem, true);
                    }
                } else if (isQueue) {
                    if (!queued.add(visitorId)) {
                        data.skipQueueEntry(list.line, "QUEUE for " + id + " repeats visitor ID " + visitorId);
                        ids.remove();
                    } else if (data.legacy) {
                        data.registrations.putIfAbsent(visitorId, list.line);
                    } else if (!data.registrations.containsKey(visitorId)) {
                        data.report(list.line, "QUEUE for " + id + " references inactive visitor ID " + visitorId, true);
                    }
                }
            }
        }
    }

    // Builds a fresh park from validated definitions and references.
    private static Park buildPark(LoadData data) {
        Park park = new Park();
        park.restoreVisitorRegistry(data.visitors, data.registrations.keySet());
        park.restoreStaffRegistry(data.staff);
        List<String> attractionIds = new ArrayList<>(data.attractions.keySet());
        Collections.sort(attractionIds);
        for (String id : attractionIds) {
            AttractionEntry entry = data.attractions.get(id);
            Attraction attraction = entry.attraction;
            attraction.restoreProgress(entry.cycles, data.staff.get(entry.operatorId),
                    resolveVisitors(data, data.queues.get(id)),
                    resolveVisitors(data, data.histories.get(id)));
            if (!park.registerAttraction(attraction, false)) {
                throw new IllegalStateException("could not attach restored attraction " + id);
            }
        }
        for (Toilet toilet : data.toilets.values()) {
            if (!park.registerToilet(toilet, false)) {
                throw new IllegalStateException("could not attach restored facility " + toilet.getId());
            }
        }
        return park;
    }

    // Resolves the validated IDs in their original order.
    private static List<Visitor> resolveVisitors(LoadData data, VisitorIds list) {
        List<Visitor> visitors = new ArrayList<>();
        for (int id : list.ids) {
            visitors.add(data.visitors.get(id));
        }
        return visitors;
    }

    /**
     * Holds definitions, relationships and diagnostics while a backup is checked.
     */
    private static final class LoadData {
        private final boolean legacy;
        private final String fileName;
        private final Map<Integer, Staff> staff = new HashMap<>();
        private final Map<Integer, Visitor> visitors = new HashMap<>();
        private final Map<Integer, Integer> registrations = new HashMap<>();
        private final Map<String, AttractionEntry> attractions = new HashMap<>();
        private final Map<String, Toilet> toilets = new HashMap<>();
        private final Map<String, VisitorIds> queues = new HashMap<>();
        private final Map<String, VisitorIds> histories = new HashMap<>();
        private final Map<Integer, List<String>> diagnostics = new HashMap<>();
        private boolean hasErrors;
        private int warningCount;
        private int skippedQueueEntries;

        // Starts a load with no parsed records or diagnostics.
        private LoadData(boolean legacy, String fileName) {
            this.legacy = legacy;
            this.fileName = fileName;
        }

        // Counts each skipped queue entry and records its warning.
        private void skipQueueEntry(int line, String reason) {
            report(line, reason + " (queue entry skipped)", false);
            skippedQueueEntries++;
        }

        // Records a problem and tracks whether it prevents a consistent restore.
        private void report(int line, String reason, boolean fatal) {
            String diagnostic = "[REFUSED] " + (fatal ? "Restore error" : "Warning")
                    + " at line " + line + " in " + fileName + ": " + reason;
            List<String> lineDiagnostics = diagnostics.get(line);
            if (lineDiagnostics == null) {
                lineDiagnostics = new ArrayList<>();
                diagnostics.put(line, lineDiagnostics);
            }
            lineDiagnostics.add(diagnostic);
            if (fatal) {
                hasErrors = true;
            } else {
                warningCount++;
            }
        }
    }

    /**
     * Stores an attraction definition until its references have been resolved.
     */
    private static final class AttractionEntry {
        private final int line;
        private final Attraction attraction;
        private final int cycles;
        private final Integer operatorId;

        // Keeps the parsed fields and their source line for diagnostics.
        private AttractionEntry(int line, Attraction attraction, int cycles, Integer operatorId) {
            this.line = line;
            this.attraction = attraction;
            this.cycles = cycles;
            this.operatorId = operatorId;
        }
    }

    /**
     * Stores the ordered IDs and source line of a queue or history.
     */
    private static final class VisitorIds {
        private final int line;
        private final List<Integer> ids;

        // Creates a parsed list of visitor references.
        private VisitorIds(int line, List<Integer> ids) {
            this.line = line;
            this.ids = ids;
        }
    }
}