package snapshot;

import java.util.*;

public class Main {
    public static void main(String[] args) {
        runTestSnapshotAlgorithm();
        System.out.println("All assertions passed.");
    }

    private static void runTestSnapshotAlgorithm() {
        Engine engine = new Engine();

        // Register three processes: 0,1,2
        Process p0 = engine.registerProcess(0);
        Process p1 = engine.registerProcess(1);
        Process p2 = engine.registerProcess(2);

        // Connect them in a ring: 0->1, 1->2, 2->0
        engine.connect(0, 1);
        engine.connect(1, 2);
        engine.connect(2, 0);

        // Step 1: Initiate snapshot at process 0
        engine.initiateSnapshot(0);

        // Step 2: After snapshot initiation, each process sends a normal message
        p0.send(1, 100); // message from 0 to 1
        p1.send(2, 200); // message from 1 to 2
        p2.send(0, 300); // message from 2 to 0

        // Step 3: Run the simulation (process all events)
        engine.run();

        // Retrieve and verify the global snapshot
        Collection<SnapshotRecord> snapshot = engine.getGlobalSnapshot();

        // Expected: each process's local state is 0 (no normal messages received before markers)
        for (SnapshotRecord rec : snapshot) {
            if (rec.localState != 0) {
                throw new AssertionError("Process " + rec.processId + " local state expected 0 but was " + rec.localState);
            }
        }

        // Expected: each channel contains exactly one in‑transit message with the payloads 100,200,300
        Map<String, Integer> expected = new HashMap<>();
        expected.put("0->1", 100);
        expected.put("1->2", 200);
        expected.put("2->0", 300);

        for (SnapshotRecord rec : snapshot) {
            for (Map.Entry<String, List<Integer>> entry : rec.channelStates.entrySet()) {
                String chId = entry.getKey();
                List<Integer> msgs = entry.getValue();
                Integer expectedPayload = expected.get(chId);
                if (expectedPayload == null) {
                    // This channel belongs to another process; ignore
                    continue;
                }
                if (msgs.size() != 1) {
                    throw new AssertionError("Channel " + chId + " expected 1 in‑transit message but found " + msgs.size());
                }
                if (!msgs.get(0).equals(expectedPayload)) {
                    throw new AssertionError("Channel " + chId + " expected payload " + expectedPayload + " but found " + msgs.get(0));
                }
            }
        }
    }
}
