package snapshot;

import java.util.*;

public class Message {
    public final int payload;
    public final boolean isMarker;

    public Message(int payload, boolean isMarker) {
        this.payload = payload;
        this.isMarker = isMarker;
    }

    public static Message marker() {
        return new Message(0, true);
    }

    public static Message normal(int payload) {
        return new Message(payload, false);
    }

    @Override
    public String toString() {
        return isMarker ? "MARKER" : "MSG(" + payload + ")";
    }
}

public class SnapshotRecord {
    public final int processId;
    public final int localState;
    public final Map<String, List<Integer>> channelStates; // channelId -> list of payloads

    public SnapshotRecord(int processId, int localState, Map<String, List<Integer>> channelStates) {
        this.processId = processId;
        this.localState = localState;
        this.channelStates = Collections.unmodifiableMap(new HashMap<>(channelStates));
    }
}
