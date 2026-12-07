// ParkIO

import java.io.BufferedReader;
import java.io.BufferedWriter;
import java.io.File;
import java.io.FileReader;
import java.io.FileWriter;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.Collections;
import java.util.HashMap;
import java.util.HashSet;
import java.util.Iterator;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Set;
import java.util.function.BooleanSupplier;

/**
 * Saves and restores the park using a versioned text file.
 */
public final class ParkIO {
    private static final String HEADER = "PARK\t4";
    private static final String LEGACY_HEADER = "PARK\t3";
    private static final String END_MARKER = "END";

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

            boolean hasPrevious = destination.exists();
            if (hasPrevious) {
                if (previous.exists()) {
                    throw new IOException("The backup path is already in use: " + previous + ".");
                }
                if (!destination.renameTo(previous)) {
                    throw new IOException("Could not move the current save to " + previous + ".");
                }
            }
            if (!temp.renameTo(destination)) {
                if (hasPrevious) {
                    if (destination.exists() || !previous.renameTo(destination)) {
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
     * Restores a PARK 4 backup or a legacy PARK 3 backup with records. Skips damaged records and
     * invalid visitor references in a complete backup. Keeps queue and history order and the first
     * occurrence of each queued visitor.
     *
     * @param file the backup file to read
     * @return a new park, or {@code null} if the backup cannot be recovered or is a legacy
     *         header-only file that needs confirmation
     */
    public static Park load(File file) {
        return load(file, () -> false);
    }

    // A header-only PARK 3 file may be an empty backup or a truncated one.
    static Park load(File file, BooleanSupplier confirmLegacyEmpty) {
        if (!file.exists()) {
            System.out.println("[ERROR] Restore failed: backup file is missing: " + file + ".");
            return null;
        }
        LoadData data;
        boolean legacyEmpty;
        try (BufferedReader reader = new BufferedReader(new FileReader(file, StandardCharsets.UTF_8))) {
            String header = reader.readLine();
            boolean legacy = LEGACY_HEADER.equals(header);
            if (!legacy && !HEADER.equals(header)) {
                System.out.println("[ERROR] Restore failed at line 1 in " + file
                        + ": missing or unsupported park file header. Use PARK 4 or PARK 3.");
                return null;
            }
            data = new LoadData(file.getName());
            String line;
            int lineNumber = 1;
            while ((line = reader.readLine()) != null) {
                lineNumber++;
                if (!legacy && END_MARKER.equals(line)) {
                    break;
                }
                parseLine(line, lineNumber, data);
            }
            if (!legacy && line == null) {
                System.out.println("[ERROR] Restore failed for " + file
                        + ": missing END marker. The backup may be truncated.");
                return null;
            }
            if (!legacy && reader.readLine() != null) {
                System.out.println("[ERROR] Restore failed at line " + (lineNumber + 1) + " in " + file
                        + ": unexpected data after the END marker.");
                return null;
            }
            legacyEmpty = legacy && lineNumber == 1;
        } catch (IOException e) {
            System.out.println("[ERROR] Restore failed: could not read " + file + ": " + e.getMessage());
            return null;
        }

        if (legacyEmpty) {
            System.out.println("[WARN] Legacy PARK 3 backup " + file
                    + " contains only a header. It may be empty or truncated.");
            if (!confirmLegacyEmpty.getAsBoolean()) {
                System.out.println("[REFUSED] Restore cancelled because the empty legacy backup was not confirmed.");
                return null;
            }
        }

        // Check the saved IDs after reading all the rows.
        validateReferences(data);
        for (int lineNumber : sortedNumericKeys(data.diagnostics)) {
            for (String diagnostic : data.diagnostics.get(lineNumber)) {
                System.out.println(diagnostic);
            }
        }
        if (data.warningCount > 0 && data.staff.isEmpty() && data.visitors.isEmpty()
                && data.attractions.isEmpty() && data.toilets.isEmpty()) {
            System.out.println("[ERROR] Restore failed for " + file + ": no valid park data could be recovered.");
            return null;
        }

        Park restored;
        try {
            restored = buildPark(data);
        } catch (IllegalStateException | IllegalArgumentException e) {
            System.out.println("[ERROR] Restore failed for " + file + ": " + e.getMessage());
            return null;
        }
        if (data.warningCount == 0) {
            System.out.println("[CHECK] Restored park from " + file + ".");
        } else {
            System.out.println("[CHECK] Partially restored park from " + file + " with " + data.warningCount
                    + " warning(s). See warnings above.");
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
            operators.put(attraction.getId(), attraction.getOperator());
        }

        try (BufferedWriter writer = new BufferedWriter(new FileWriter(file, StandardCharsets.UTF_8))) {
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
            writer.write(END_MARKER);
            writer.newLine();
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
        // Decode the facility ID in a visitor list and validate its numeric tokens separately.
        boolean visitorList = kind.equals("QUEUE") || kind.equals("HISTORY");
        int fieldsToDecode = visitorList ? Math.min(fields.length, 2) : fields.length;
        try {
            for (int i = 1; i < fieldsToDecode; i++) {
                fields[i] = unescape(fields[i]);
            }
            switch (kind) {
                case "STAFF":
                    requireFieldCount(fields, 5);
                    int employeeId = parseInteger(fields[1], "staff ID", 1);
                    Staff employee = new Staff(employeeId, fields[2], parseInteger(fields[3], "age", 0), fields[4]);
                    if (data.staff.containsKey(employeeId)) {
                        data.warn(lineNumber, "duplicate staff ID " + employeeId + " (record skipped)");
                    } else {
                        data.staff.put(employeeId, employee);
                    }
                    break;
                case "VISITOR":
                    requireFieldCount(fields, 7);
                    int visitorId = parseInteger(fields[1], "visitor ID", 1);
                    int height = parseInteger(fields[5], "height", 1);
                    boolean healthWarning = parseBoolean(fields[6], "health declaration");
                    Visitor visitor = new Visitor(visitorId, fields[2], parseInteger(fields[3], "age", 0),
                            fields[4], height, healthWarning);
                    if (data.visitors.containsKey(visitorId)) {
                        data.warn(lineNumber, "duplicate visitor ID " + visitorId + " (record skipped)");
                    } else {
                        data.visitors.put(visitorId, visitor);
                    }
                    break;
                case "REGISTERED":
                    requireFieldCount(fields, 2);
                    int registeredId = parseInteger(fields[1], "registered visitor ID", 1);
                    if (data.registrations.putIfAbsent(registeredId, lineNumber) != null) {
                        data.warn(lineNumber, "duplicate registration for visitor ID " + registeredId + " (record skipped)");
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
            int idField = kind.equals("ATTRACTION") ? 2 : 1;
            String record = fields.length > idField ? kind + " for " + fields[idField] : kind;
            data.warn(lineNumber, record + ": " + e.getMessage() + " (record skipped)");
        }
    }

    private static void parseAttraction(String[] fields, int lineNumber, LoadData data) {
        requireFieldCount(fields, 13);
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
                boolean suspended = parseBoolean(fields[9], "ride suspension status");
                int minimumAge = parseInteger(fields[10], "minimum age", 0);
                int maximumAge = parseInteger(fields[11], "maximum age", 0);
                int minimumHeight = parseInteger(fields[12], "minimum height", 1);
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
            data.warn(lineNumber, "duplicate facility ID " + id + " (record skipped)");
        }
    }

    private static void parseToilet(String[] fields, int lineNumber, LoadData data) {
        requireFieldCount(fields, 6);
        Toilet toilet = new Toilet(fields[1], fields[2]);
        toilet.restoreInspection(parseBoolean(fields[3], "toilet inspection status"),
                parseBoolean(fields[4], "toilet suspension status"), fields[5]);
        String id = toilet.getId();
        if (data.attractions.containsKey(id) || data.toilets.putIfAbsent(id, toilet) != null) {
            data.warn(lineNumber, "duplicate facility ID " + id + " (record skipped)");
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

    // Parses the ordered visitor references, skipping each invalid ID individually.
    private static void parseVisitorList(String[] fields, int lineNumber, Map<String, VisitorIds> lists, LoadData data) {
        requireFieldCount(fields, 3);
        String attractionId = Person.requireText(fields[1], "Attraction ID");
        String kind = fields[0];
        if (lists.containsKey(attractionId)) {
            data.warn(lineNumber, "duplicate " + kind + " record for " + attractionId + " (record skipped)");
            return;
        }
        List<Integer> ids = new ArrayList<>();
        if (!fields[2].isEmpty()) {
            for (String id : fields[2].split(",", -1)) {
                try {
                    ids.add(parseInteger(id, "visitor ID", 1));
                } catch (IllegalArgumentException e) {
                    data.warn(lineNumber, kind + " for " + attractionId + " has invalid visitor ID '" + id
                            + "' (entry skipped)");
                }
            }
        }
        lists.put(attractionId, new VisitorIds(lineNumber, ids));
    }

    // Checks operator and visitor references once all definitions are available.
    private static void validateReferences(LoadData data) {
        Iterator<Map.Entry<Integer, Integer>> registrations = data.registrations.entrySet().iterator();
        while (registrations.hasNext()) {
            Map.Entry<Integer, Integer> entry = registrations.next();
            if (!data.visitors.containsKey(entry.getKey())) {
                data.warn(entry.getValue(), "registration references unknown visitor ID " + entry.getKey()
                        + " (record skipped)");
                registrations.remove();
            }
        }
        for (Map.Entry<String, AttractionEntry> item : data.attractions.entrySet()) {
            String id = item.getKey();
            AttractionEntry attraction = item.getValue();
            if (attraction.operatorId != null && !data.staff.containsKey(attraction.operatorId)) {
                data.warn(attraction.line, "unknown operator ID " + attraction.operatorId + " for " + id
                        + " (operator assignment skipped)");
            }
            if (!data.queues.containsKey(id)) {
                data.warn(attraction.line, "missing QUEUE record for " + id + " (restored with an empty queue)");
            }
            if (!data.histories.containsKey(id)) {
                data.warn(attraction.line, "missing HISTORY record for " + id + " (restored with an empty history)");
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
                data.warn(list.line, kind + " references unknown attraction ID " + id + " (record skipped)");
                continue;
            }
            Set<Integer> queued = new HashSet<>();
            Iterator<Integer> ids = list.ids.iterator();
            while (ids.hasNext()) {
                int visitorId = ids.next();
                String problem;
                if (!data.visitors.containsKey(visitorId)) {
                    problem = "references unknown visitor ID ";
                } else if (isQueue && !data.registrations.containsKey(visitorId)) {
                    problem = "references inactive visitor ID ";
                } else if (isQueue && !queued.add(visitorId)) {
                    problem = "repeats visitor ID ";
                } else {
                    continue;
                }
                data.warn(list.line, kind + " for " + id + " " + problem + visitorId + " (entry skipped)");
                ids.remove();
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
        if (list == null) {
            return Collections.emptyList();
        }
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
        private final String fileName;
        private final Map<Integer, Staff> staff = new HashMap<>();
        private final Map<Integer, Visitor> visitors = new HashMap<>();
        private final Map<Integer, Integer> registrations = new HashMap<>();
        private final Map<String, AttractionEntry> attractions = new HashMap<>();
        private final Map<String, Toilet> toilets = new HashMap<>();
        private final Map<String, VisitorIds> queues = new HashMap<>();
        private final Map<String, VisitorIds> histories = new HashMap<>();
        private final Map<Integer, List<String>> diagnostics = new HashMap<>();
        private int warningCount;

        // Starts a load with no parsed records or diagnostics.
        private LoadData(String fileName) {
            this.fileName = fileName;
        }

        // Records a warning so diagnostics can be printed in file order.
        private void warn(int line, String reason) {
            String diagnostic = "[WARN] At line " + line + " in " + fileName + ": " + reason;
            diagnostics.computeIfAbsent(line, key -> new ArrayList<>()).add(diagnostic);
            warningCount++;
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