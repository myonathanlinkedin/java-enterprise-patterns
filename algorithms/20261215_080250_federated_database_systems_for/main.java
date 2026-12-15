import java.util.*;

public class Main {
    public static void main(String[] args) {
        // Build first in-memory data source
        InMemoryDataSource ds1 = new InMemoryDataSource();
        Schema employeeSchema = new Schema(Arrays.asList(
                new Column("emp_id", Integer.class),
                new Column("name", String.class),
                new Column("dept_id", Integer.class)
        ));
        List<Row> employeeRows = Arrays.asList(
                new Row(mapOf("emp_id", 1, "name", "Alice", "dept_id", 10)),
                new Row(mapOf("emp_id", 2, "name", "Bob", "dept_id", 20)),
                new Row(mapOf("emp_id", 3, "name", "Carol", "dept_id", 10))
        );
        ds1.addTable("employees", new Table(employeeSchema, employeeRows));

        // Build second in-memory data source
        InMemoryDataSource ds2 = new InMemoryDataSource();
        Schema departmentSchema = new Schema(Arrays.asList(
                new Column("dept_id", Integer.class),
                new Column("dept_name", String.class)
        ));
        List<Row> departmentRows = Arrays.asList(
                new Row(mapOf("dept_id", 10, "dept_name", "HR")),
                new Row(mapOf("dept_id", 20, "dept_name", "Engineering")),
                new Row(mapOf("dept_id", 30, "dept_name", "Marketing"))
        );
        ds2.addTable("departments", new Table(departmentSchema, departmentRows));

        // Register tables to engine
        Map<String, DataSource> tableMap = new HashMap<>();
        tableMap.put("employees", ds1);
        tableMap.put("departments", ds2);
        FederatedEngine engine = new FederatedEngine(tableMap);

        // ---------- Test 1: Simple projection ----------
        Query q1 = new Query.Builder()
                .select("emp_id", "name")
                .from("employees")
                .build();
        Table result1 = engine.execute(q1);
        assertEquals(3, result1.getRows().size(), "Test1 row count");
        assertColumnNames(result1.getSchema(), Arrays.asList("employees.emp_id", "employees.name"));

        // ---------- Test 2: Join with matching rows ----------
        Query q2 = new Query.Builder()
                .select("employees.name", "departments.dept_name")
                .from("employees", "departments")
                .join("employees", "dept_id", "departments", "dept_id")
                .build();
        Table result2 = engine.execute(q2);
        assertEquals(3, result2.getRows().size(), "Test2 row count");
        assertColumnNames(result2.getSchema(), Arrays.asList("employees.name", "departments.dept_name"));
        Set<String> names = new HashSet<>();
        for (Row r : result2.getRows()) {
            names.add((String) r.get("employees.name"));
        }
        assertTrue(names.containsAll(Arrays.asList("Alice", "Bob", "Carol")), "Test2 names");

        // ---------- Test 3: Join with no matching rows ----------
        // Add a table with non-overlapping keys
        InMemoryDataSource ds3 = new InMemoryDataSource();
        Schema extraSchema = new Schema(Arrays.asList(
                new Column("dept_id", Integer.class),
                new Column("location", String.class)
        ));
        List<Row> extraRows = Arrays.asList(
                new Row(mapOf("dept_id", 99, "location", "Remote"))
        );
        ds3.addTable("extra", new Table(extraSchema, extraRows));
        tableMap.put("extra", ds3);
        // Recreate engine to include new mapping
        engine = new FederatedEngine(tableMap);
        Query q3 = new Query.Builder()
                .select("*")
                .from("departments", "extra")
                .join("departments", "dept_id", "extra", "dept_id")
                .build();
        Table result3 = engine.execute(q3);
        assertEquals(0, result3.getRows().size(), "Test3 empty join result");

        // ---------- Test 4: Empty source table ----------
        InMemoryDataSource dsEmpty = new InMemoryDataSource();
        Schema emptySchema = new Schema(Arrays.asList(
                new Column("id", Integer.class),
                new Column("value", String.class)
        ));
        dsEmpty.addTable("empty_table", new Table(emptySchema, Collections.emptyList()));
        tableMap.put("empty_table", dsEmpty);
        engine = new FederatedEngine(tableMap);
        Query q4 = new Query.Builder()
                .select("*")
                .from("empty_table")
                .build();
        Table result4 = engine.execute(q4);
        assertEquals(0, result4.getRows().size(), "Test4 empty table rows");
        assertColumnNames(result4.getSchema(), Arrays.asList("empty_table.id", "empty_table.value"));

        // ---------- Test 5: Duplicate column names across tables ----------
        // Query selecting dept_id from both tables (qualified)
        Query q5 = new Query.Builder()
                .select("employees.dept_id", "departments.dept_id")
                .from("employees", "departments")
                .join("employees", "dept_id", "departments", "dept_id")
                .build();
        Table result5 = engine.execute(q5);
        assertEquals(3, result5.getRows().size(), "Test5 row count");
        assertColumnNames(result5.getSchema(), Arrays.asList("employees.dept_id", "departments.dept_id"));
        for (Row r : result5.getRows()) {
            Integer eId = (Integer) r.get("employees.dept_id");
            Integer dId = (Integer) r.get("departments.dept_id");
            assertEquals(eId, dId, "Test5 matching dept_id values");
        }

        System.out.println("All tests passed.");
    }

    // Helper to create map literals (Java 8 compatible)
    private static Map<String, Object> mapOf(Object... keyVals) {
        if (keyVals.length % 2 != 0) {
            throw new IllegalArgumentException("Odd number of arguments for map creation");
        }
        Map<String, Object> map = new HashMap<>();
        for (int i = 0; i < keyVals.length; i += 2) {
            map.put((String) keyVals[i], keyVals[i + 1]);
        }
        return map;
    }

    // Simple assertion utilities
    private static void assertEquals(Object expected, Object actual, String message) {
        if (!Objects.equals(expected, actual)) {
            throw new AssertionError(message + " - Expected: " + expected + ", Actual: " + actual);
        }
    }

    private static void assertTrue(boolean condition, String message) {
        if (!condition) {
            throw new AssertionError(message);
        }
    }

    private static void assertColumnNames(Schema schema, List<String> expectedNames) {
        List<String> actual = new ArrayList<>();
        for (Column c : schema.getColumns()) {
            actual.add(c.getName());
        }
        if (!actual.equals(expectedNames)) {
            throw new AssertionError("Schema column mismatch. Expected: " + expectedNames + ", Actual: " + actual);
        }
    }
}
