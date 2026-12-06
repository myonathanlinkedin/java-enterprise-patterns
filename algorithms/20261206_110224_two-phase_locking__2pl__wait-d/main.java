package tpm;

public class Main {
    public static void main(String[] args) {
        LockManager lm = new LockManager();

        // ---------- Test 1: Basic shared lock compatibility ----------
        Transaction t1 = lm.beginTransaction();
        Transaction t2 = lm.beginTransaction();

        assert lm.lockShared(t1, "X") : "t1 should acquire shared lock on X";
        assert lm.lockShared(t2, "X") : "t2 should also acquire shared lock on X";

        // Release and commit
        lm.unlock(t1, "X");
        lm.unlock(t2, "X");
        lm.commit(t1);
        lm.commit(t2);

        // ---------- Test 2: Exclusive vs shared (wait‑die) ----------
        Transaction older = lm.beginTransaction(); // timestamp 3
        Transaction younger = lm.beginTransaction(); // timestamp 4

        assert lm.lockExclusive(older, "Y") : "older gets exclusive lock on Y";

        // Younger requests shared lock -> must abort (younger is younger)
        boolean youngerGotLock = lm.lockShared(younger, "Y");
        assert !youngerGotLock : "younger should not get lock (wait‑die abort)";
        assert younger.getState() == TxState.ABORTED : "younger must be aborted";

        // Older releases and commits
        lm.unlock(older, "Y");
        lm.commit(older);

        // ---------- Test 3: Older waits for younger ----------
        Transaction tYoung = lm.beginTransaction(); // ts 5
        Transaction tOld = lm.beginTransaction();   // ts 6

        assert lm.lockExclusive(tYoung, "Z") : "young gets exclusive lock on Z";

        // Older requests shared lock -> should wait (no abort)
        boolean waitResult = lm.lockShared(tOld, "Z");
        assert !waitResult : "older must wait (cannot acquire now)";
        assert tOld.getState() == TxState.GROWING : "older stays in GROWING while waiting";

        // Young releases, allowing older to acquire
        lm.unlock(tYoung, "Z");
        // After unlock, waiting request should be granted automatically
        // Verify that older now holds the lock
        // (We cannot directly query internal state; we attempt another lock which should succeed instantly)
        assert lm.lockShared(tOld, "Z") : "older should now hold shared lock after waiting";

        lm.commit(tOld);
        lm.commit(tYoung);

        // ---------- Test 4: 2PL shrinking violation ----------
        Transaction txA = lm.beginTransaction();
        Transaction txB = lm.beginTransaction();

        assert lm.lockShared(txA, "A") : "txA acquires shared lock on A";
        lm.unlock(txA, "A"); // txA now in shrinking phase

        // Any further lock request must cause abort
        boolean afterShrink = lm.lockExclusive(txA, "B");
        assert !afterShrink : "txA should abort after shrinking";
        assert txA.getState() == TxState.ABORTED : "txA must be aborted due to 2PL violation";

        // Ensure txB can still operate normally
        assert lm.lockExclusive(txB, "B") : "txB acquires exclusive lock on B";
        lm.commit(txB);

        // ---------- Test 5: Upgrade from shared to exclusive ----------
        Transaction txU = lm.beginTransaction();
        assert lm.lockShared(txU, "U") : "txU gets shared lock on U";
        // No other holder, upgrade should succeed
        assert lm.lockExclusive(txU, "U") : "txU upgrades to exclusive lock on U";
        lm.commit(txU);

        // ---------- Test 6: Upgrade blocked by another shared holder ----------
        Transaction txS1 = lm.beginTransaction();
        Transaction txS2 = lm.beginTransaction();
        assert lm.lockShared(txS1, "V") : "txS1 gets shared lock on V";
        assert lm.lockShared(txS2, "V") : "txS2 gets shared lock on V";

        // txS1 attempts upgrade -> must wait (older? both same age order)
        boolean upgradeResult = lm.lockExclusive(txS1, "V");
        assert !upgradeResult : "txS1 cannot upgrade while txS2 holds shared lock";

        // Release one shared holder, then upgrade should succeed
        lm.unlock(txS2, "V");
        // Waiting request should be granted automatically
        assert lm.lockExclusive(txS1, "V") : "txS1 should now acquire exclusive after other releases";

        lm.commit(txS1);

        System.out.println("All tests passed.");
    }
}
