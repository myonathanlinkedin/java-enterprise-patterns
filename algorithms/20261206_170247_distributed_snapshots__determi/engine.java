package snapshot;

import java.util.*;

public class Process {
    private final int id;
    private final Map<Integer, Process> outgoing = new HashMap<>();
    private final Set<Integer> incoming = new HashSet<>();

    // Local state: number of normal messages received
    private int localCounter = 0;

    // Snapshot related fields
    private boolean snapshotRecorded = false;
    private int snapshotState = 0;
    private final Map<String, List<Integer>> channelSnapshots = new HashMap<>();
    private final Set<String> markersReceived = new HashSet<>();

    private final Engine engine;

    public Process(int id, Engine engine) {
        this.id = id;
        this.engine = engine;
    }

    public int getId() {
        return id;
    }

    public void addOutgoing(Process dest) {
        outgoing.put(dest.getId(), dest);
    }

    public void addIncoming(int srcId) {
        incoming.add(srcId);
    }

    /** Send a normal message to a destination process. */
    public void send(int destId, int payload) {
        Message msg = Message.normal(payload);
        engine.scheduleDelivery(this.id, destId, msg);
    }

    /** Initiate a snapshot from this process. */
    public void initiateSnapshot() {
        // Record own state
        recordOwnState();
        // Send marker on all outgoing channels
        for (int destId : outgoing.keySet()) {
            engine.scheduleDelivery(this.id, destId, Message.marker());
        }
    }

    /** Receive a message (normal or marker) from a given channel. */
    public void receive(Message msg, String channelId) {
        if (msg.isMarker) {
            handleMarker(channelId);
        } else {
            handleNormal(msg, channelId);
        }
    }

    private void handleNormal(Message msg, String channelId) {
        // Update local state
        localCounter++;

        // If we have already recorded our state but not yet received marker on this channel,
        // the message is in transit and must be recorded.
        if (snapshotRecorded && !markersReceived.contains(channelId)) {
            channelSnapshots.computeIfAbsent(channelId, k -> new ArrayList<>()).add(msg.payload);
        }
    }

    private void handleMarker(String channelId) {
        if (!snapshotRecorded) {
            // First marker on any channel: record own state now
            recordOwnState();
        }
        // Record that this channel's state is now complete
        markersReceived.add(channelId);
        // Ensure a list exists for this channel (empty if no in‑transit messages)
        channelSnapshots.computeIfAbsent(channelId, k -> new ArrayList<>());

        // If this is the first marker, propagate markers on outgoing channels
        if (snapshotRecorded && markersReceived.size() == 1) {
            for (int destId : outgoing.keySet()) {
                engine.scheduleDelivery(this.id, destId, Message.marker());
            }
        }

        // If markers have been received on all incoming channels, snapshot for this process is done
        if (markersReceived.size() == incoming.size()) {
            engine.reportSnapshot(this.id, new SnapshotRecord(id, snapshotState, channelSnapshots));
        }
    }

    private void recordOwnState() {
        snapshotRecorded = true;
        snapshotState = localCounter;
        // Initialize empty channel snapshot lists for all incoming channels
        for (int srcId : incoming) {
            String chId = channelId(srcId, this.id);
            channelSnapshots.putIfAbsent(chId, new ArrayList<>());
        }
    }

    private static String channelId(int src, int dst) {
        return src + "->" + dst;
    }
}

public class Engine {
    private final Map<Integer, Process> processes = new HashMap<>();
    private final Queue<DeliveryEvent> eventQueue = new ArrayDeque<>();
    private final Map<Integer, SnapshotRecord> completedSnapshots = new HashMap<>();

    /** Register a process in the engine. */
    public Process registerProcess(int id) {
        Process p = new Process(id, this);
        processes.put(id, p);
        return p;
    }

    /** Connect two processes with a unidirectional channel src -> dst. */
    public void connect(int srcId, int dstId) {
        Process src = processes.get(srcId);
        Process dst = processes.get(dstId);
        if (src == null || dst == null) {
            throw new IllegalArgumentException("Both processes must be registered before connecting.");
        }
        src.addOutgoing(dst);
        dst.addIncoming(srcId);
    }

    /** Schedule a delivery event (normal or marker). */
    public void scheduleDelivery(int srcId, int dstId, Message msg) {
        String chId = srcId + "->" + dstId;
        eventQueue.add(new DeliveryEvent(dstId, msg, chId));
    }

    /** Initiate a snapshot from the given process id. */
    public void initiateSnapshot(int initiatorId) {
        Process initiator = processes.get(initiatorId);
        if (initiator == null) {
            throw new IllegalArgumentException("Initiator process not found.");
        }
        initiator.initiateSnapshot();
    }

    /** Process all pending events. */
    public void run() {
        while (!eventQueue.isEmpty()) {
            DeliveryEvent ev = eventQueue.poll();
            Process target = processes.get(ev.targetId);
            if (target == null) {
                throw new IllegalStateException("Target process missing for event.");
            }
            target.receive(ev.message, ev.channelId);
        }
    }

    /** Called by a process when its snapshot is complete. */
    public void reportSnapshot(int processId, SnapshotRecord record) {
        completedSnapshots.put(processId, record);
    }

    /** Retrieve the global snapshot after all processes have reported. */
    public Collection<SnapshotRecord> getGlobalSnapshot() {
        if (completedSnapshots.size() != processes.size()) {
            throw new IllegalStateException("Snapshot not yet complete for all processes.");
        }
        return Collections.unmodifiableCollection(completedSnapshots.values());
    }

    /** Simple container for a delivery event. */
    private static class DeliveryEvent {
        final int targetId;
        final Message message;
        final String channelId;

        DeliveryEvent(int targetId, Message message, String channelId) {
            this.targetId = targetId;
            this.message = message;
            this.channelId = channelId;
        }
    }
}
