package federated;

import java.util.*;

public class Main {
    public static void main(String[] args) {
        runAllTests();
        System.out.println("All tests passed.");
    }

    private static void runAllTests() {
        testSingleSourceSelectAll();
        testProjection();
        testWhereFilter();
        testFederatedUnion();
        testAliasCollision();
        testUnknownAlias();
    }

    // Helper to build rows quickly
    private static Core.Row row(Object... kv) {
        if (kv.length % 2 != 0) {
            throw new IllegalArgumentException("Even number of arguments required");
        }
        Map<String, Object> map = new LinkedHashMap<>();
        for (int i = 0; i < kv.length; i += 2) {
            map.put((String) kv[i], kv[i + 1]);
        }
        return new Core.Row(map);
    }

    private static Core.Table table(Core.Row... rows) {
        return new Core.Table(Arrays.asList(rows));
    }

    private static void testSingleSourceSelectAll() {
        Core.Table t = table(
                row("id", 1, "name", "Alice"),
                row("id", 2, "name", "Bob")
        );
        Core.InMemoryDataSource ds = new Core.InMemoryDataSource(t);
        Core.FederatedEngine fe = new Core.FederatedEngine();
        fe.register("users", ds);

        List<Core.Row> result = fe.select("users", null, null, null);
        assert result.size() == 2 : "Expected 2 rows";
        assert result.contains(row("id", 1, "name", "Alice"));
        assert result.contains(row("id", 2, "name", "Bob"));
    }

    private static void testProjection() {
        Core.Table t = table(
                row("id", 1, "name", "Alice", "age", 30),
                row("id", 2, "name", "Bob", "age", 25)
        );
        Core.InMemoryDataSource ds = new Core.InMemoryDataSource(t);
        Core.FederatedEngine fe = new Core.FederatedEngine();
        fe.register("people", ds);

        List<Core.Row> result = fe.select("people", List.of("name", "age"), null, null);
        assert result.size() == 2 : "Projection size mismatch";
        assert result.contains(row("name", "Alice", "age", 30));
        assert result.contains(row("name", "Bob", "age", 25));
    }

    private static void testWhereFilter() {
        Core.Table t = table(
                row("id", 1, "status", "active"),
                row("id", 2, "status", "inactive"),
                row("id", 3, "status", "active")
        );
        Core.InMemoryDataSource ds = new Core.InMemoryDataSource(t);
        Core.FederatedEngine fe = new Core.FederatedEngine();
        fe.register("accounts", ds);

        List<Core.Row> result = fe.select("accounts", List.of("id"), "status", "active");
        assert result.size() == 2 : "Expected 2 active rows";
        assert result.contains(row("id", 1));
        assert result.contains(row("id", 3));
    }

    private static void testFederatedUnion() {
        Core.Table t1 = table(
                row("id", 1, "type", "A"),
                row("id", 2, "type", "A")
        );
        Core.Table t2 = table(
                row("id", 3, "type", "B"),
                row("id", 4, "type", "B")
        );
        Core.FederatedEngine fe = new Core.FederatedEngine();
        fe.register("src1", new Core.InMemoryDataSource(t1));
        fe.register("src2", new Core.InMemoryDataSource(t2));

        List<Core.Row> result = fe.federatedSelect(
                List.of("src1", "src2"),
                List.of("id"),
                null,
                null
        );
        assert result.size() == 4 : "Union should contain 4 rows";
        assert result.contains(row("id", 1));
        assert result.contains(row("id", 2));
        assert result.contains(row("id", 3));
        assert result.contains(row("id", 4));
    }

    private static void testAliasCollision() {
        Core.FederatedEngine fe = new Core.FederatedEngine();
        fe.register("dup", new Core.InMemoryDataSource(table()));
        boolean caught = false;
        try {
            fe.register("dup", new Core.InMemoryDataSource(table()));
        } catch (IllegalArgumentException e) {
            caught = true;
        }
        assert caught : "Expected exception on duplicate alias registration";
    }

    private static void testUnknownAlias() {
        Core.FederatedEngine fe = new Core.FederatedEngine();
        boolean caught = false;
        try {
            fe.select("missing", null, null, null);
        } catch (IllegalArgumentException e) {
            caught = true;
        }
        assert caught : "Expected exception on unknown alias query";
    }
}
