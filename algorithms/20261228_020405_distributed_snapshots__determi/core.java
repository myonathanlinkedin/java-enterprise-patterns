import java.util.*;

public class Core {
    public enum MsgType { DATA, MARKER }

    public static class Message {
        public final MsgType type;
        public final String payload;
        public Message(MsgType type, String payload) {
            this.type = type;
            this.payload = payload;
        }
    }

    public static class Channel {
        public final Process from;
        public final Process to;
        private final Queue<Message> buffer = new ArrayDeque<>();

        public Channel(Process from, Process to) {
            this.from = from;
            this.to = to;
        }

        public void send(Message m) {
            buffer.add(m);
        }

        public Message receive() {
            return buffer.poll();
        }

        public boolean hasMessages() {
            return !buffer.isEmpty();
        }

        @Override
        public boolean equals(Object o) {
            if (this == o) return true;
            if (!(o instanceof Channel)) return false;
            Channel c = (Channel) o;
            return from == c.from && to == c.to;
        }

        @Override
        public int hashCode() {
            return Objects.hash(from, to);
        }
    }

    public static class Process {
        public final int id;
        public final List<Channel> outgoing = new ArrayList<>();
        public final List<Channel> incoming = new ArrayList<>();
        public final List<String> localState = new ArrayList<>();

        private final Map<Channel, List<Message>> recordedMessages = new HashMap<>();
        private final Set<Channel> markerReceived = new HashSet<>();
        private boolean stateRecorded = false;

        public Process(int id) {
            this.id = id;
        }

        public void addOutgoing(Channel ch) {
            outgoing.add(ch);
        }

        public void addIncoming(Channel ch) {
            incoming.add(ch);
        }

        public void sendData(String payload, Process to) {
            Channel ch = getChannelTo(to);
            if (ch == null) throw new IllegalArgumentException("No channel to target");
            ch.send(new Message(MsgType.DATA, payload));
        }

        private Channel getChannelTo(Process to) {
            for (Channel ch : outgoing) if (ch.to == to) return ch;
            return null;
        }

        public void receive(Message m, Channel ch) {
            if (m.type == MsgType.DATA) {
                if (stateRecorded && !markerReceived.contains(ch)) {
                    recordedMessages.computeIfAbsent(ch, k -> new ArrayList<>()).add(m);
                }
                localState.add("P"+id+" received "+m.payload);
            } else { // MARKER
                handleMarker(ch);
            }
        }

        public void initiateSnapshot() {
            recordState();
            for (Channel ch : outgoing) {
                ch.send(new Message(MsgType.MARKER, null));
            }
        }

        private void handleMarker(Channel ch) {
            if (!stateRecorded) {
                recordState();
                for (Channel oc : outgoing) {
                    oc.send(new Message(MsgType.MARKER, null));
                }
            }
            markerReceived.add(ch);
        }

        private void recordState() {
            stateRecorded = true;
        }

        public Snapshot getSnapshot() {
            Snapshot snap = new Snapshot();
            snap.processStates.put(id, new ArrayList<>(localState));
            for (Map.Entry<Channel, List<Message>> e : recordedMessages.entrySet()) {
                snap.channelStates.put(e.getKey(), new ArrayList<>(e.getValue()));
            }
            return snap;
        }
    }

    public static class Snapshot {
        public final Map<Integer, List<String>> processStates = new HashMap<>();
        public final Map<Channel, List<Message>> channelStates = new HashMap<>();
    }

    public static void deliverAll(List<Process> processes) {
        boolean progress;
        do {
            progress = false;
            for (Process p : processes) {
                for (Channel ch : p.incoming) {
                    Message m;
                    while ((m = ch.receive()) != null) {
                        p.receive(m, ch);
                        progress = true;
                    }
                }
            }
        } while (progress);
    }
}
