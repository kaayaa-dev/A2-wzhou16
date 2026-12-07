# A2-wzhou16

A Java theme park simulator. The program runs eight demonstrations in order and then opens the system menu. Each demonstration creates its own test data and reports its result.

## Build and run

Open a terminal in the extracted `A2-wzhou16` directory. Use JDK 11 or later.

```sh
javac -encoding UTF-8 -d out -sourcepath src src/AssignmentTwo.java
java -cp out AssignmentTwo
```

With no arguments, the program runs Parts 1 through 8 before reading input. Each Part has its own heading and a blank line separates consecutive Parts. After the eighth Part finishes, the program prints a completion message and opens the system menu.

Pass a number from `1` to `8` to run a single Part and exit. For example, this command runs Part 5.

```sh
java -cp out AssignmentTwo 5
```

### System menu

| Option | Action |
| --- | --- |
| `1` | Run all eight demonstrations again |
| `2` | Open interactive park management |
| `3` | Choose and run one demonstration |
| `4` | View the guide |
| `0` | Exit |

The program returns to this menu after a demonstration run or after displaying the guide.

### Interactive park management

| Part | Submenu options |
| --- | --- |
| `1` People and Visitor Profiles | `1` register a visitor, `2` find an active visitor, `3` list profiles by ID, `4` list profiles by age, `5` change name, `6` change ticket type, `7` try changing age, `8` try changing height, `9` register staff, `10` find staff by ID, `11` list staff |
| `2` Facilities and Inspection | `1` list facilities, `2` register one, `3` find one, `4` modify one, `5` assign an operator, `6` remove an operator, `7` start an inspection, `8` finish it, `9` inspect or reinspect immediately, `10` view inspection status |
| `3` Waiting Lines and Transfer | `1` join a queue, `2` view a queue, `3` cancel a queue entry, `4` transfer to another queue, `5` take the next waiting visitor. A successful join or transfer displays the destination queue. |
| `4` Visit History and Sorting | `1` view history and admission count, `2` check whether a visitor was served, `3` print history by age, `4` print history by name then ID |
| `5` Eligibility and Operating Cycles | `1` set ride eligibility, `2` run one cycle. The console displays the attraction state before and after the attempt, including when a cycle is refused. |
| `6` Registration and Park Attendance | `1` register a facility, `2` find a facility, `3` view park totals, `4` view visits by visitor ID, `5` deregister a visitor, `6` reactivate a visitor |
| `7` Backup and Restore | `1` save, `2` restore, `3` view the park summary, `4` start a new sample park after confirmation, `5` view an attraction's operator, cycles, queue, and history, including after a restore |
| `8` Concurrent Operation | `1` run one concurrent round on the current park. The console reports admissions for that round and the cumulative total, or reports an incomplete round. |

| Current menu | What entering `0` at `Choice` does |
| --- | --- |
| Interactive Part submenu | Returns to the interactive main menu |
| Interactive main menu or demonstration selector | Returns to the system menu |
| System menu | Exits the program |

The console creates a sample park and lists its facility and staff IDs the first time you enter interactive management. Returning to the system menu and running demonstrations preserves the interactive park. A successful load or a confirmed reset replaces it. A failed load leaves it available.

After an interactive action, the console returns to the same submenu. Enter one response per line and press Enter. Use `y` or `n` to confirm or decline an action. An invalid response prompts for another entry. The program exits normally at the end of input.

### Suggested walkthrough

1. Run `java -cp out AssignmentTwo` and wait for all eight PASS results. At the system menu choose `2`, then open Part `1` and choose `1` to register visitor `42`. Use Ada, age 23, Day Pass, and 160 cm. Enter `n` for the health declaration.
2. Enter `0` twice to return to the system menu. Choose `3` then `5` to run only the Part 5 demonstration. Back at the system menu, choose `1` to rerun all eight. Choose `2` to return to the interactive park, then Part `1`, option `2`, and visitor ID `42`. Ada is still registered.
3. Enter `0` to return to interactive management. Open Part `3` and choose `1` to add Ada to `R01`, then repeat for `S01`. Each successful join prints the new queue. Enter `0`, open Part `8`, and choose `1` to run a concurrent round. In a fresh sample park this gives 2 round admissions and 2 cumulative park admissions.
4. Return to interactive management and open Part `6`. Use `3` to view totals and `4` with ID `42` to view Ada's visits. Choose `5` and deregister Ada. Repeat `3` and `4` to verify that the earlier admissions are still recorded.
5. Return to interactive management and open Part `7`. Choose `1` to save to `my-park.txt`, then choose `2` to restore it. Choose `5` and enter `R01` to inspect the restored operator, cycle count, queue, and history. Enter `0` three times to leave the submenu, return to the system menu, and exit.

### Output prefixes

| Prefix | Meaning |
| --- | --- |
| `[CREATE]` | Creates or registers an object, one object per line |
| `[UPDATE]` | Updates a state or profile. Profile changes show the old and new values. |
| `[CHECK]` | Shows a snapshot, advisory message, or verification summary |
| `[REFUSED]` | Identifies the affected visitor or facility and gives the reason for refusal |
| `[TEST]` | Introduces a load scenario and its expected result |
| `[WARN]` | Reports a save-file problem that can be skipped |
| `[ERROR]` | Gives the reason a save file could not be loaded |
| `[RESULT]` | Reports the result at the end of a Part |

## Demonstration checklist

| Argument | Feature | Expected results |
| --- | --- | --- |
| `1` | Staff and visitor profiles | The operator, inspector, and four visitors are each printed once in full. After sorting, only visitor names and ages are displayed. Visitor 12 changes to a Family Pass. Invalid age and height changes are rejected, preserving 5 years and 105 cm. |
| `2` | Inspection and reinspection | Operators are assigned and removed. The same inspector uses `Staff.inspect()` on a ride and a toilet. Both facilities stay closed after a failed inspection and reopen after passing reinspection. |
| `3` | Queues and transfers | R03 shows A, B, C, and D, then B, C, and D after A is removed. Declining a cancellation preserves the entry. Confirming it removes the entry. Declining C's transfer or choosing an ineligible destination preserves both queues. After C transfers successfully, R03 contains B and D, while S03 contains A, E, and C. C is still in a queue and cannot deregister. |
| `4` | Visit history | A visitor object with the same ID matches a history entry. The total is 3 admissions. The demonstration prints admission order, age order, and name-then-ID order, then verifies the original order. |
| `5` | Eligibility and operation | A family ride accepts a five-year-old visitor and displays a health advisory. A different ride rejects the same visitor. Rides and shows list each visitor served before printing the cycle summary. A ride refuses to run without an operator, with an empty queue, during inspection, or while suspended after failing an inspection. A staffed show with an empty queue completes a cycle and prints only the cycle summary. |
| `6` | Park registration and attendance | Visitor 42 joins a queue, is refused a duplicate spot, then joins again after the first cycle. The ride records 2 admissions for 1 distinct visitor. The visitor also attends a show, and history reflects a later ticket change. After deregistration, the park still reports 3 admissions and 1 distinct visitor. Reactivation reuses the same profile with age and height locked. |
| `7` | Save and restore | The demonstration runs the five cases below. After a normal load, it checks each field and displays the operator, cycle count, queue, and history for both attractions. The restored ride initially refuses to operate because it is suspended. After passing reinspection, it serves two queued visitors. |
| `8` | Concurrent operation | Two workers each run one cycle at an attraction. The main thread waits for both workers to finish before printing `Ride 2 + Show 3 = park total 5.` |

## Registration and queue rules

- A visitor profile requires a positive ID, a nonblank name, an age from 0 to 120 years, and a height from 1 to 300 cm. Initial registration locks age and height. The lock remains in place after deregistration, reactivation, or restoration. Conflicting profiles with the same ID are rejected.
- Registration, queues, and history can reference the same visitor profile. `Park.findVisitor()` looks up active registrations. A ticket update shows the old and new values, and history entries referencing that profile show the current ticket. A visitor must leave every queue before deregistering.
- A registered attraction uses the park's staff profile for its operator. A new operator ID is added to the roster on a successful assignment or attraction registration. If the same ID already has a different name, age, or role, the park refuses the assignment or registration and keeps the existing operator.
- Both `Park.enqueueVisitor()` and a registered attraction's public `enqueueVisitor()` resolve the park's visitor profile by ID and check eligibility. Ride age limits and minimum height are inclusive. Shows accept actively registered visitors. A health declaration displays an advisory, and eligible visitors can still join. Standalone attractions apply their own eligibility rules.
- A visitor can hold one position per queue. After being served or cancelling, the visitor can join again. Every completed visit remains in the history.
- A confirmed cancellation removes the first matching entry in that attraction's queue. A transfer requires two different attractions in the same park, an active registration, an entry in the source queue, eligibility for the destination, and confirmation. The visitor must be absent from the destination queue. Both queue changes occur in one synchronized operation on the park. Transfers are refused while workers are active.

The same attraction lock protects the attraction's `Park` reference. `Attraction.attachToPark()` writes the reference under that lock, and `getPark()` reads it under the same lock. A standalone attraction handles queueing, dequeuing, cancellation, visit recording, and cycles within its synchronized block. A registered attraction copies the reference to a local variable under the lock and releases the attraction lock before calling the park. After completing a local cycle, a worker gets the park through `getPark()` and updates the park-wide admission count.

## Part 7 save and restore

| Scenario | Expected results |
| --- | --- |
| `normal.txt` | Verifies facilities, operators, ride eligibility and inspection status, visitor profiles, active registrations, queue order, history, and cycle counts. Visitor 75 remains registered without queueing. Visitor 71's profile and history are retained after deregistration. R07 stays suspended until it passes reinspection. |
| `missing.txt` | Reports the missing file, returns `null`, and proceeds to the next case. |
| `bad-queue.txt` | Restores R07's queue from `999,74,abc,73` to `74,73`. Both `999` and `abc` produce a warning with the line number and attraction ID. R07's history and S07's data are preserved, and the park still records 3 admissions. |
| `bad-history.txt` | R07's history is changed to `72,999`. The loader reports the line number and R07, skips 999, and restores visitor 72 in R07 and visitor 73 in S07. The park records 2 admissions. |
| `bad-ride.txt` | R07's capacity is set to zero. The loader reports the invalid facility row and skips R07 and its lists. S07 retains its queue and history, and the park records 1 admission. |

The table shows the normal restored state before reinspection and the next cycle.

| Attraction | Operator ID | Queue order | History order | Cycles |
| --- | ---: | --- | --- | ---: |
| R07 | 701 | 74, 73 | 72, 71 | 1 |
| S07 | 702 | 72, 74 | 73 | 1 |

Each damaged sample is copied separately from the normal save. The demonstration attempts to remove its temporary files when finished. If it cannot prepare the samples, Part 7 reports the reason and the default run continues to Part 8 and the menu.

Backup files use UTF-8. Saving writes a temporary file before replacing the destination. Restore fails if the file cannot be read or its header is unsupported. For a readable `PARK 3` file, restore skips bad records and reports their line numbers. It skips invalid or unknown visitor IDs individually in queues and histories. Queues retain only registered visitors and keep the first occurrence of each ID. Histories preserve repeat visits and visits by deregistered visitors.

Saving and loading use the `PARK 3` format. Separate `REGISTERED` records store active visitor IDs. Saves also include staff registered in the interactive console, including unassigned staff, and toilet inspection states. Earlier `PARK 3` files are supported using the facilities and staff recorded in those files.

## Source locations for the recording

| Concept | Source location | Demonstration |
| --- | --- | --- |
| Validation and encapsulation | `Person.setAge()`, `Visitor.setHeightCm()`, `Visitor.lockMeasurements()` | Invalid inputs in Part 1 and locked measurements after deregistration in Part 6 |
| Inheritance and eligibility | `Attraction.enqueueVisitor()`, `Ride.getQueueRefusalReason()` | The same visitor gets different results at two rides in Part 5 |
| Interfaces and state | `Inspectable`, `InspectionState`, `Staff.inspect()` | Failed inspections and reopening in Part 2, and a restored ride refusing to operate in Part 7 |
| Profiles and registration | `Park.registerVisitor()`, `Park.unregisterVisitor()`, `Park.countDistinctVisitors()` | The park keeps 3 admissions for 1 distinct visitor after deregistration in Part 6 |
| FIFO and synchronization | `Attraction.dequeueVisitor()`, `Attraction.cancelQueueByVisitorId()`, `Park.transferVisitor()` | Head-of-queue removal, unchanged positions after a refused transfer, and arrival at the destination tail in Part 3 |
| Duplicate queue entries | `Attraction.screenAndQueue()` | An ID holds one queue position at a time, and the visitor can return after being served in Part 6 |
| Ordered history | `Attraction.printHistory()`, `getHistoryByAge()`, `getHistoryByNameThenId()` | The three display orders in Part 4 |
| Load validation | `ParkIO.load()`, `parseVisitorList()`, `validateVisitorLists()` | Bad queue and history entries are skipped, and an invalid ride leaves the other facility available in Part 7 |
| Concurrent attendance | `ParkOperations.runConcurrentCycles()`, `Park.recordAdmissions()` | Both workers finish before the program reports 5 admissions in Part 8 |
