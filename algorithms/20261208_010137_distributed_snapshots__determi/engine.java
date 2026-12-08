import java.util.*;

class Process {
    final int id;
    private int sentCount = 0;

    final List<Channel> outgoing = new ArrayList<>();
    final List<Channel> incoming = new ArrayList<>();

    // Snapshot related fields
    private boolean snapshotRecorded = false;
    private final Map<String, List<Message>> channelMessageBuffer = new HashMap<>();
    private final Set<String> pendingMarkerChannels = new HashSet<>();

    // Reference to engine for reporting snapshot completion
    private final DistributedSystemEngine engine;

    Process(int id, DistributedSystemEngine engine) {
        this.id = id;
        this.engine = engine;
    }

    void addOutgoing(Channel ch) {
        outgoing.add(ch);
    }

    void addIncoming(Channel ch) {
        incoming.add(ch);
    }

    // Application-level send
    void sendApplication(String payload) {
        Message msg = Message.application(payload);
        for (Channel ch : outgoing) {
            ch.send(msg);
        }
        sentCount++;
    }

    // Internal: send marker on all outgoing channels
    private void sendMarkerOnAllOutgoing() {
        Message marker = Message.marker();
        for (Channel ch : outgoing) {
            ch.send(marker);
        }
    }

    // Initiate snapshot (called by engine)
    void initiateSnapshot() {
        if (snapshotRecorded) return; // already in progress
        recordLocalState();
        sendMarkerOnAllOutgoing();
    }

    // Receive a message from a channel
    void receive(Message msg, Channel ch) {
        if (msg.type == MessageType.MARKER) {
            handleMarker(ch);
        } else {
            handleApplicationMessage(msg, ch);
        }
    }

    private void handleApplicationMessage(Message msg, Channel ch) {
        // If we are recording and haven't yet seen marker on this channel, buffer it
        if (snapshotRecorded && pendingMarkerChannels.contains(ch.id)) {
            channelMessageBuffer.get(ch.id).add(msg);
        }
        // Application logic could be added here (e.g., processing), but not needed for snapshot
    }

    private void handleMarker(Channel ch) {
        if (!snapshotRecorded) {
            // First marker received
            recordLocalState();
            // For the channel on which marker arrived, its state is empty (by definition)
            // No need to add anything; buffer already initialized empty
            pendingMarkerChannels.remove(ch.id);
            sendMarkerOnAllOutgoing();
        } else {
            // Subsequent marker on another incoming channel
            pendingMarkerChannels.remove(ch.id);
        }

        // If all markers received, report snapshot to engine
        if (snapshotRecorded && pendingMarkerChannels.isEmpty()) {
            reportSnapshot();
        }
    }

    private void recordLocalState() {
        snapshotRecorded = true;
        // Initialize buffers for each incoming channel
        for (Channel inc : incoming) {
            channelMessageBuffer.put(inc.id, new ArrayList<>());
            pendingMarkerChannels.add(inc.id);
        }
        // If there are no incoming channels, we can report immediately
        if (pendingMarkerChannels.isEmpty()) {
            reportSnapshot();
        }
    }

    private void reportSnapshot() {
        ProcessState state = new ProcessState(sentCount);
        // Deep copy of channel buffers
        Map<String, List<Message>> channelCopy = new HashMap<>();
        for (Map.Entry<String, List<Message>> e : channelMessageBuffer.entrySet()) {
            channelCopy.put(e.getKey(), new ArrayList<>(e.getValue()));
        }
        ProcessSnapshot ps = new ProcessSnapshot(id, state, channelCopy);
        engine.receiveProcessSnapshot(ps);
    }

    // Reset snapshot fields (used for multiple test runs)
    void resetSnapshotState() {
        snapshotRecorded = false;
        channelMessageBuffer.clear();
        pendingMarkerChannels.clear();
    }

    // Accessors for testing
    int getSentCount() {
        return sentCount;
    }
}

class DistributedSystemEngine {
    private final List<Process> processes = new ArrayList<>();
    private final List<Channel> channels = new ArrayList<>();

    // Collection of snapshots from processes
    private final Map<Integer, ProcessSnapshot> collectedSnapshots = new HashMap<>();

    // Factory methods
    Process createProcess(int id) {
        Process p = new Process(id, this);
        processes.add(p);
        return p;
    }

    Channel createChannel(Process src, Process dst) {
        Channel ch = new Channel(src, dst);
        src.addOutgoing(ch);
        dst.addIncoming(ch);
        channels.add(ch);
        return ch;
    }

    // Initiate snapshot from a given process id
    void initiateSnapshot(int initiatorId) {
        Process initiator = getProcessById(initiatorId);
        if (initiator == null) throw new IllegalArgumentException("Invalid initiator id");
        // Clear any previous snapshot data
        collectedSnapshots.clear();
        for (Process p : processes) {
            p.resetSnapshotState();
        }
        initiator.initiateSnapshot();
    }

    // Run the simulation until all channel queues are empty
    void runUntilQuiescent() {
        boolean progress;
        do {
            progress = false;
            for (Channel ch : channels) {
                if (ch.hasPending()) {
                    Message msg = ch.poll();
                    ch.dst.receive(msg, ch);
                    progress = true;
                }
            }
        } while (progress);
    }

    // Called by processes when they finish their local snapshot
    void receiveProcessSnapshot(ProcessSnapshot ps) {
        collectedSnapshots.put(ps.processId, ps);
    }

    // After all processes have reported, assemble global snapshot
    GlobalSnapshot assembleGlobalSnapshot() {
        if (collectedSnapshots.size() != processes.size()) {
            throw new IllegalStateException("Not all processes have reported their snapshots");
        }
        Map<Integer, ProcessState> procStates = new HashMap<>();
        Map<String, List<Message>> chanStates = new HashMap<>();
        for (ProcessSnapshot ps : collectedSnapshots.values()) {
            procStates.put(ps.processId, ps.state);
            // For each incoming channel of this process, store its recorded messages
            for (Map.Entry<String, List<Message>> e : ps.channelStates.entrySet()) {
                chanStates.put(e.getKey(), e.getValue());
            }
        }
        return new GlobalSnapshot(procStates, chanStates);
    }

    // Helper
    private Process getProcessById(int id) {
        for (Process p : processes) {
            if (p.id == id) return p;
        }
        return null;
    }

    // Accessors for tests
    List<Process> getProcesses() {
        return Collections.unmodifiableList(processes);
    }

    List<Channel> getChannels() {
        return Collections.unmodifiableList(channels);
    }
}
