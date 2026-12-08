import java.util.*;

enum MessageType {
    APPLICATION,
    MARKER
}

class Message {
    final MessageType type;
    final String payload; // null for MARKER

    Message(MessageType type, String payload) {
        this.type = type;
        this.payload = payload;
    }

    static Message marker() {
        return new Message(MessageType.MARKER, null);
    }

    static Message application(String payload) {
        return new Message(MessageType.APPLICATION, payload);
    }

    @Override
    public String toString() {
        return type == MessageType.MARKER ? "MARKER" : "APP(" + payload + ")";
    }
}

class Channel {
    final String id; // e.g., "0->1"
    final Process src;
    final Process dst;
    final Queue<Message> queue = new ArrayDeque<>();

    Channel(Process src, Process dst) {
        this.src = src;
        this.dst = dst;
        this.id = src.id + "->" + dst.id;
    }

    void send(Message msg) {
        queue.add(msg);
    }

    boolean hasPending() {
        return !queue.isEmpty();
    }

    Message poll() {
        return queue.poll();
    }
}

class ProcessState {
    final int sentCount; // number of application messages sent by this process

    ProcessState(int sentCount) {
        this.sentCount = sentCount;
    }

    @Override
    public boolean equals(Object o) {
        if (this == o) return true;
        if (!(o instanceof ProcessState)) return false;
        ProcessState that = (ProcessState) o;
        return sentCount == that.sentCount;
    }

    @Override
    public int hashCode() {
        return Objects.hash(sentCount);
    }

    @Override
    public String toString() {
        return "ProcessState{sentCount=" + sentCount + '}';
    }
}

class ProcessSnapshot {
    final int processId;
    final ProcessState state;
    final Map<String, List<Message>> channelStates; // key = incoming channel id

    ProcessSnapshot(int processId, ProcessState state, Map<String, List<Message>> channelStates) {
        this.processId = processId;
        this.state = state;
        this.channelStates = channelStates;
    }
}

class GlobalSnapshot {
    final Map<Integer, ProcessState> processStates;
    final Map<String, List<Message>> channelStates; // all channels (incoming side)

    GlobalSnapshot(Map<Integer, ProcessState> processStates, Map<String, List<Message>> channelStates) {
        this.processStates = processStates;
        this.channelStates = channelStates;
    }
}
