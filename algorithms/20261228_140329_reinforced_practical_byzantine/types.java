package pbft;

import java.util.Objects;

/**
 * Core data types for the PBFT simulation.
 */
public class Types {

    /** Types of PBFT messages. */
    public enum MessageType {
        PRE_PREPARE,
        PREPARE,
        COMMIT
    }

    /**
     * Immutable PBFT message.
     */
    public static final class Message {
        public final int view;          // view number (static for this demo)
        public final int seq;           // sequence number (static for this demo)
        public final MessageType type;  // message kind
        public final int senderId;      // replica that sent the message
        public final int value;         // client request value (only for PRE_PREPARE/PREPARE/COMMIT)

        public Message(int view, int seq, MessageType type, int senderId, int value) {
            this.view = view;
            this.seq = seq;
            this.type = type;
            this.senderId = senderId;
            this.value = value;
        }

        @Override
        public boolean equals(Object o) {
            if (this == o) return true;
            if (!(o instanceof Message)) return false;
            Message message = (Message) o;
            return view == message.view &&
                    seq == message.seq &&
                    senderId == message.senderId &&
                    value == message.value &&
                    type == message.type;
        }

        @Override
        public int hashCode() {
            return Objects.hash(view, seq, type, senderId, value);
        }

        @Override
        public String toString() {
            return "Message{" +
                    "view=" + view +
                    ", seq=" + seq +
                    ", type=" + type +
                    ", senderId=" + senderId +
                    ", value=" + value +
                    '}';
        }
    }

    /**
     * State kept by each replica.
     */
    public static final class ReplicaState {
        public final int view = 0;               // fixed view for this demo
        public final int seq = 0;                // fixed sequence number for this demo
        // committed values: seq -> value (null if not committed)
        private final java.util.Map<Integer, Integer> committed = new java.util.HashMap<>();

        public void commit(int seq, int value) {
            committed.put(seq, value);
        }

        public Integer getCommitted(int seq) {
            return committed.get(seq);
        }
    }
}
