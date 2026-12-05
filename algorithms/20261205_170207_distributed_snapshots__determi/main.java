import java.util.*;

public class Main {
    public static void main(String[] args) {
        testRingSnapshot();
        System.out.println("All tests passed.");
    }

    // Test a 3‑process ring using the Chandy‑Lamport algorithm
    private static void testRingSnapshot() {
        // Create processes
        Process p0 = new Process(0);
        Process p1 = new Process(1);
        Process p2 = new Process(2);

        // Create channels (ring topology)
        Channel c0to1 = new Channel(p0, p1, 0);
        Channel c1to2 = new Channel(p1, p2, 1);
        Channel c2to0 = new Channel(p2, p0, 2);

        // Wire channels to processes
        p0.addOutgoing(c0to1);
        p0.addIncoming(c2to0);

        p1.addOutgoing(c1to2);
        p1.addIncoming(c0to1);

        p2.addOutgoing(c2to0);
        p2.addIncoming(c1to2);

        List<Process> all = Arrays.asList(p0, p1, p2);
        List<Channel> allChannels = Arrays.asList(c0to1, c1to2, c2to0);

        // Helper to run the simulation until no pending events
        Runnable drain = () -> {
            boolean progress;
            do {
                progress = false;
                for (Process p : all) {
                    while (p.processNextEvent()) {
                        progress = true;
                    }
                }
            } while (progress);
        };

        // Phase 1: send a few messages before snapshot
        p0.sendMessage(1, c0to1); // p0 -> p1
        p1.sendMessage(1, c1to2); // p1 -> p2
        p2.sendMessage(1, c2to0); // p2 -> p0
        drain.run();

        // Capture total messages sent before snapshot
        int messagesBeforeSnapshot = 3; // each payload is 1

        // Phase 2: initiate snapshot at p0
        p0.initiateSnapshot();

        // Immediately after initiation, send more messages (these should be recorded on channels where marker not yet arrived)
        p1.sendMessage(1, c1to2); // p1 -> p2 (may be recorded on c1to2)
        p2.sendMessage(1, c2to0); // p2 -> p0 (may be recorded on c2to0)
        p0.sendMessage(1, c0to1); // p0 -> p1 (may be recorded on c0to1)

        // Drain remaining events (including marker propagation)
        drain.run();

        // Verify that each process has completed its snapshot
        for (Process p : all) {
            if (!p.isSnapshotComplete()) {
                throw new AssertionError("Process " + p.getPid() + " did not complete snapshot.");
            }
        }

        // Collect snapshots
        List<Snapshot> snapshots = new ArrayList<>();
        for (Process p : all) {
            snapshots.add(p.buildSnapshot());
        }

        // Compute global state according to the snapshot
        int sumLocalStates = 0;
        int sumChannelMsgs = 0;
        for (Snapshot s : snapshots) {
            sumLocalStates += s.getLocalState();
            sumChannelMsgs += s.totalRecordedMessages();
        }

        // The total number of messages that have been *sent* up to the point where all markers have been received
        // equals messagesBeforeSnapshot + messages sent after initiation but before each corresponding marker.
        // In this deterministic schedule, exactly the three messages sent after initiation are recorded on the channels.
        int expectedChannelMsgs = 3; // the three post‑snapshot messages
        int expectedLocalStates = messagesBeforeSnapshot + expectedChannelMsgs; // each message increments receiver's state

        if (sumLocalStates != expectedLocalStates) {
            throw new AssertionError("Local state sum mismatch. Expected " + expectedLocalStates + " but got " + sumLocalStates);
        }
        if (sumChannelMsgs != expectedChannelMsgs) {
            throw new AssertionError("Channel message count mismatch. Expected " + expectedChannelMsgs + " but got " + sumChannelMsgs);
        }

        // Additional sanity: each channel's recorded messages should be exactly those sent after snapshot initiation
        Map<Integer, List<Message>> recordedPerChannel = new HashMap<>();
        for (Snapshot s : snapshots) {
            for (Map.Entry<Integer, List<Message>> e : s.getChannelMessages().entrySet()) {
                recordedPerChannel.computeIfAbsent(e.getKey(), k -> new ArrayList<>()).addAll(e.getValue());
            }
        }
        // Verify counts per channel
        if (recordedPerChannel.getOrDefault(0, Collections.emptyList()).size() != 1) {
            throw new AssertionError("Channel 0->1 should have recorded 1 message.");
        }
        if (recordedPerChannel.getOrDefault(1, Collections.emptyList()).size() != 1) {
            throw new AssertionError("Channel 1->2 should have recorded 1 message.");
        }
        if (recordedPerChannel.getOrDefault(2, Collections.emptyList()).size() != 1) {
            throw new AssertionError("Channel 2->0 should have recorded 1 message.");
        }
    }
}
