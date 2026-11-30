import java.util.ArrayList;
import java.util.HashMap;

public class SuffixAutomaton {
    private static class State {
        int len;                     // length of longest string in this equivalence class
        int link;                    // suffix link
        HashMap<Character, Integer> next = new HashMap<>(); // transitions

        State(int len) {
            this.len = len;
        }
    }

    private final ArrayList<State> st; // all states
    private int last;                  // index of state representing whole string

    /**
     * Constructs a suffix automaton for the given string.
     * The construction runs in O(|s|) time and uses O(|s|) memory.
     *
     * @param s the source string (may be empty)
     */
    public SuffixAutomaton(String s) {
        st = new ArrayList<>();
        st.add(new State(0)); // root
        st.get(0).link = -1;
        last = 0;
        for (char c : s.toCharArray()) {
            extend(c);
        }
    }

    // Adds character c to the automaton, extending all suffixes.
    private void extend(char c) {
        int cur = st.size();
        st.add(new State(st.get(last).len + 1));
        int p = last;
        while (p != -1 && !st.get(p).next.containsKey(c)) {
            st.get(p).next.put(c, cur);
            p = st.get(p).link;
        }
        if (p == -1) {
            st.get(cur).link = 0;
        } else {
            int q = st.get(p).next.get(c);
            if (st.get(p).len + 1 == st.get(q).len) {
                st.get(cur).link = q;
            } else {
                int clone = st.size();
                State cloned = new State(st.get(p).len + 1);
                cloned.next.putAll(st.get(q).next);
                cloned.link = st.get(q).link;
                st.add(cloned);
                while (p != -1 && st.get(p).next.get(c) == q) {
                    st.get(p).next.put(c, clone);
                    p = st.get(p).link;
                }
                st.get(q).link = st.get(cur).link = clone;
            }
        }
        last = cur;
    }

    /**
     * Checks whether the automaton contains the given pattern as a substring.
     *
     * @param t pattern to test
     * @return true iff t occurs in the original string
     */
    public boolean contains(String t) {
        int v = 0;
        for (char c : t.toCharArray()) {
            Integer nxt = st.get(v).next.get(c);
            if (nxt == null) {
                return false;
            }
            v = nxt;
        }
        return true;
    }

    /**
     * Returns the number of states in the automaton.
     * For a string of length n the bound is ≤ 2n‑1.
     *
     * @return state count
     */
    public int size() {
        return st.size();
    }
}
