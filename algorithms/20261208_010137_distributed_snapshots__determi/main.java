import java.util.*;

public class Main {
    public static void main(String[] args) {
        // Enable assertions
        ClassLoader.getSystemClassLoader().setDefaultAssertionStatus(true);

        // Build a ring of three processes: 0 -> 1 -> 2 -> 0
        DistributedSystemEngine engine = new DistributedSystemEngine();

        Process p0 = engine.createProcess(0);
        Process p1 = engine.createProcess(1);
        Process p2 = engine.createProcess(2);

        Channel c0to1 = engine.createChannel(p0, p1);
        Channel c1to2 = engine.createChannel(p1, p2);
        Channel c2to0 = engine.createChannel(p2, p0);

        // Step 1: each process sends one application message
        p0.sendApplication("msgA");
        p1.sendApplication("msgB");
        p2.sendApplication("msgC");

        // At this point, each channel contains exactly one application message
        assert c0to1.hasPending() && c0to1.queue.peek().type == MessageType.APPLICATION;
        assert c1to2.hasPending() && c1to2.queue.peek().type == MessageType.APPLICATION;
        assert c2to0.hasPending() && c2to0.queue.peek().type == MessageType.APPLICATION;

        // Step 2: initiate snapshot at process 0
        engine.initiateSnapshot(0);

        // Run the system until all markers have been propagated and snapshot is complete
        engine.runUntilQuiescent();

        // Assemble global snapshot
        GlobalSnapshot snapshot = engine.assembleGlobalSnapshot();

        // Expected snapshot:
        // Process states: each sentCount == 1
        // Channel states:
        //   - 0->1 : empty (marker arrived before any further messages)
        //   - 1->2 : empty
        //   - 2->0 : contains the message sent by process 2 ("msgC")
        // Verify process states
        for (Process p : engine.getProcesses()) {
            ProcessState ps = snapshot.processStates.get(p.id);
            assert ps != null : "Missing process state for " + p.id;
            assert ps.sentCount == 1 : "Process " + p.id + " expected sentCount 1, got " + ps.sentCount;
        }

        // Verify channel states
        for (Channel ch : engine.getChannels()) {
            List<Message> msgs = snapshot.channelStates.get(ch.id);
            assert msgs != null : "Missing channel state for " + ch.id;
            if (ch.id.equals("2->0")) {
                // Should contain exactly one message with payload "msgC"
                assert msgs.size() == 1 : "Channel 2->0 expected 1 message, got " + msgs.size();
                Message m = msgs.get(0);
                assert m.type == MessageType.APPLICATION : "Channel 2->0 expected application message";
                assert "msgC".equals(m.payload) : "Channel 2->0 expected payload 'msgC', got " + m.payload;
            } else {
                // Other channels should be empty
                assert msgs.isEmpty() : "Channel " + ch.id + " expected empty, got " + msgs.size() + " messages";
            }
        }

        // Additional edge case: initiate a second snapshot after delivering all pending messages
        // Deliver remaining application messages (if any)
        engine.runUntilQuiescent(); // should be no pending messages now

        // Reset system state (no new messages)
        // Initiate snapshot at process 1
        engine.initiateSnapshot(1);
        engine.runUntilQuiescent();
        GlobalSnapshot snapshot2 = engine.assembleGlobalSnapshot();

        // All processes have sentCount == 1, and all channels should be empty (no in‑flight messages)
        for (Process p : engine.getProcesses()) {
            ProcessState ps = snapshot2.processStates.get(p.id);
            assert ps.sentCount == 1 : "Second snapshot: Process " + p.id + " sentCount mismatch";
        }
        for (Channel ch : engine.getChannels()) {
            List<Message> msgs = snapshot2.channelStates.get(ch.id);
            assert msgs.isEmpty() : "Second snapshot: Channel " + ch.id + " expected empty";
        }

        System.out.println("All assertions passed. Distributed snapshot implementation works as expected.");
    }
}
