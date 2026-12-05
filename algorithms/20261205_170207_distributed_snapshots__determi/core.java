import java.util.*;

class Message {
    final int payload;
    Message(int payload) {
        this.payload = payload;
    }
}

class Channel {
    private final Process src;
    private final Process dst;
    private final int id; // unique identifier for debugging / map keys

    Channel(Process src, Process dst, int id) {
        this.src = src;
        this.dst = dst;
        this.id = id;
    }

    int getId() {
        return id;
    }

    Process getSrc() {
        return src;
    }

    Process getDst() {
        return dst;
    }

    void send(Message msg) {
        dst.enqueueMessage(msg, this);
    }

    void sendMarker() {
        dst.enqueueMarker(this);
    }
}

class Process {
    private final int pid;
    private int localState = 0;

    private final List<Channel> outgoing = new ArrayList<>();
    private final List<Channel> incoming = new ArrayList<>();

    // Event queue for this process (FIFO)
    private final Queue<Event> eventQueue = new ArrayDeque<>();

    // Snapshot related fields
    private boolean snapshotInitiated = false;
    private boolean recording = false;
    private final Set<Channel> awaitingMarker = new HashSet<>();
    private final Map<Channel, List<Message>> channelRecordings = new HashMap<>();

    Process(int pid) {
        this.pid = pid;
    }

    int getPid() {
        return pid;
    }

    int getLocalState() {
        return localState;
    }

    void addOutgoing(Channel ch) {
        outgoing.add(ch);
    }

    void addIncoming(Channel ch) {
        incoming.add(ch);
    }

    // Public API for sending a normal message
    void sendMessage(int payload, Channel ch) {
        ch.send(new Message(payload));
    }

    // Internal: enqueue a normal message event
    void enqueueMessage(Message msg, Channel ch) {
        eventQueue.add(new Event(false, msg, ch));
    }

    // Internal: enqueue a marker event
    void enqueueMarker(Channel ch) {
        eventQueue.add(new Event(true, null, ch));
    }

    // Process the next pending event; returns true if an event was processed
    boolean processNextEvent() {
        Event ev = eventQueue.poll();
        if (ev == null) {
            return false;
        }
        if (ev.isMarker) {
            handleMarker(ev.channel);
        } else {
            handleMessage(ev.message, ev.channel);
        }
        return true;
    }

    private void handleMessage(Message msg, Channel ch) {
        // Update local state
        localState += msg.payload;
        // Record if we are recording on this channel
        if (recording && awaitingMarker.contains(ch)) {
            channelRecordings.get(ch).add(msg);
        }
    }

    private void handleMarker(Channel ch) {
        if (!snapshotInitiated) {
            // First marker (or initiator)
            snapshotInitiated = true;
            recording = true;
            // Record local state implicitly (localState already holds it)
            // Start recording on all incoming channels except the one where marker arrived
            for (Channel inc : incoming) {
                if (inc != ch) {
                    awaitingMarker.add(inc);
                    channelRecordings.put(inc, new ArrayList<>());
                }
            }
            // Send markers on all outgoing channels
            for (Channel out : outgoing) {
                out.sendMarker();
            }
            // No longer record on the channel that just delivered the marker
            // (i.e., we stop recording on ch automatically)
        } else {
            // Subsequent marker on a channel we were recording
            awaitingMarker.remove(ch);
        }
    }

    // Initiate snapshot locally (equivalent to receiving a marker on a virtual self-channel)
    void initiateSnapshot() {
        if (snapshotInitiated) {
            return; // already started
        }
        // Record local state and send markers
        snapshotInitiated = true;
        recording = true;
        // Record on all incoming channels
        for (Channel inc : incoming) {
            awaitingMarker.add(inc);
            channelRecordings.put(inc, new ArrayList<>());
        }
        for (Channel out : outgoing) {
            out.sendMarker();
        }
    }

    boolean isSnapshotComplete() {
        return snapshotInitiated && awaitingMarker.isEmpty();
    }

    Snapshot buildSnapshot() {
        if (!isSnapshotComplete()) {
            throw new IllegalStateException("Snapshot not complete for process " + pid);
        }
        // Deep copy of channel recordings (convert Channel -> source pid)
        Map<Integer, List<Message>> channelMsgs = new HashMap<>();
        for (Map.Entry<Channel, List<Message>> e : channelRecordings.entrySet()) {
            channelMsgs.put(e.getKey().getSrc().getPid(), new ArrayList<>(e.getValue()));
        }
        return new Snapshot(pid, localState, channelMsgs);
    }

    // Helper class for internal event representation
    private static class Event {
        final boolean isMarker;
        final Message message; // null if marker
        final Channel channel;

        Event(boolean isMarker, Message message, Channel channel) {
            this.isMarker = isMarker;
            this.message = message;
            this.channel = channel;
        }
    }
}

class Snapshot {
    private final int pid;
    private final int localState;
    private final Map<Integer, List<Message>> channelMessages; // key = source pid

    Snapshot(int pid, int localState, Map<Integer, List<Message>> channelMessages) {
        this.pid = pid;
        this.localState = localState;
        this.channelMessages = Collections.unmodifiableMap(channelMessages);
    }

    int getPid() {
        return pid;
    }

    int getLocalState() {
        return localState;
    }

    Map<Integer, List<Message>> getChannelMessages() {
        return channelMessages;
    }

    int totalRecordedMessages() {
        int sum = 0;
        for (List<Message> msgs : channelMessages.values()) {
            sum += msgs.size();
        }
        return sum;
    }
}
