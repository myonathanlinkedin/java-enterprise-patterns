import java.util.*;

public class Main {
    public static void main(String[] args) {
        testTwoProcess();
        testRingThreeProcess();
        System.out.println("All tests passed.");
    }

    private static void testTwoProcess() {
        Core.Process p1 = new Core.Process(1);
        Core.Process p2 = new Core.Process(2);
        Core.Channel ch12 = new Core.Channel(p1, p2);
        p1.addOutgoing(ch12);
        p2.addIncoming(ch12);

        // Send data before snapshot
        p1.sendData("msg1", p2);

        // Initiate snapshot at p1
        p1.initiateSnapshot();

        // Send data after snapshot but before delivery
        p1.sendData("msg2", p2);

        // Deliver all messages
        Core.deliverAll(Arrays.asList(p1, p2));

        Core.Snapshot snap = mergeSnapshots(Arrays.asList(p1, p2));

        // Verify local states
        List<String> p1State = snap.processStates.get(1);
        List<String> p2State = snap.processStates.get(2);
        if (p1State == null || p2State == null) throw new AssertionError("Missing process state");
        if (!p1State.contains("P1 received msg1")) throw new AssertionError("P1 should have received msg1");
        if (!p2State.contains("P2 received msg1")) throw new AssertionError("P2 should have received msg1");
        if (p2State.contains("P2 received msg2")) throw new AssertionError("P2 should not have msg2 in local state");

        // Verify channel state
        List<Core.Message> chState = snap.channelStates.get(ch12);
        if (chState == null) throw new AssertionError("Missing channel state");
        if (chState.size() != 1) throw new AssertionError("Channel should have one message");
        Core.Message m = chState.get(0);
        if (m.type != Core.MsgType.DATA || !m.payload.equals("msg2")) throw new AssertionError("Incorrect message in channel state");
    }

    private static void testRingThreeProcess() {
        Core.Process p1 = new Core.Process(1);
        Core.Process p2 = new Core.Process(2);
        Core.Process p3 = new Core.Process(3);

        Core.Channel ch12 = new Core.Channel(p1, p2);
        Core.Channel ch23 = new Core.Channel(p2, p3);
        Core.Channel ch31 = new Core.Channel(p3, p1);

        p1.addOutgoing(ch12); p2.addIncoming(ch12);
        p2.addOutgoing(ch23); p3.addIncoming(ch23);
        p3.addOutgoing(ch31); p1.addIncoming(ch31);

        // Send messages around ring before snapshot
        p1.sendData("a", p2);
        p2.sendData("b", p3);
        p3.sendData("c", p1);

        // Initiate snapshot at p1
        p1.initiateSnapshot();

        // Send messages after snapshot but before delivery
        p1.sendData("x", p2);
        p2.sendData("y", p3);
        p3.sendData("z", p1);

        // Deliver all messages
        Core.deliverAll(Arrays.asList(p1, p2, p3));

        Core.Snapshot snap = mergeSnapshots(Arrays.asList(p1, p2, p3));

        // Verify each process state contains its received message before snapshot
        for (int pid : new int[]{1,2,3}) {
            List<String> state = snap.processStates.get(pid);
            if (state == null) throw new AssertionError("Missing state for P"+pid);
            String expected = "P"+pid+" received "+(pid==1?"c":pid==2?"a":"b");
            if (!state.contains(expected)) throw new AssertionError("Process "+pid+" missing expected message");
        }

        // Verify channel states contain the after-snapshot messages
        for (Core.Channel ch : new Core.Channel[]{ch12,ch23,ch31}) {
            List<Core.Message> chState = snap.channelStates.get(ch);
            if (chState == null || chState.size()!=1) throw new AssertionError("Channel "+ch.from.id+"->"+ch.to.id+" missing message");
            Core.Message m = chState.get(0);
            if (m.type != Core.MsgType.DATA) throw new AssertionError("Non-data message in channel");
            String expectedPayload = (ch==ch12?"x":ch==ch23?"y":"z");
            if (!m.payload.equals(expectedPayload)) throw new AssertionError("Incorrect payload in channel "+ch.from.id+"->"+ch.to.id);
        }
    }

    private static Core.Snapshot mergeSnapshots(List<Core.Process> processes) {
        Core.Snapshot global = new Core.Snapshot();
        for (Core.Process p : processes) {
            Core.Snapshot s = p.getSnapshot();
            global.processStates.putAll(s.processStates);
            global.channelStates.putAll(s.channelStates);
        }
        return global;
    }
}
