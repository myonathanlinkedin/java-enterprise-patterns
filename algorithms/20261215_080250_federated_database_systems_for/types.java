import java.util.*;

public class Column {
    private final String name;
    private final Class<?> type;

    public Column(String name, Class<?> type) {
        this.name = Objects.requireNonNull(name);
        this.type = Objects.requireNonNull(type);
    }

    public String getName() {
        return name;
    }

    public Class<?> getType() {
        return type;
    }
}

public class Schema {
    private final List<Column> columns;
    private final Map<String, Column> columnMap;

    public Schema(List<Column> columns) {
        this.columns = Collections.unmodifiableList(new ArrayList<>(columns));
        Map<String, Column> map = new HashMap<>();
        for (Column c : columns) {
            if (map.put(c.getName(), c) != null) {
                throw new IllegalArgumentException("Duplicate column name in schema: " + c.getName());
            }
        }
        this.columnMap = Collections.unmodifiableMap(map);
    }

    public List<Column> getColumns() {
        return columns;
    }

    public Column getColumn(String name) {
        Column c = columnMap.get(name);
        if (c == null) {
            throw new IllegalArgumentException("Column not found in schema: " + name);
        }
        return c;
    }

    public boolean hasColumn(String name) {
        return columnMap.containsKey(name);
    }
}

public class Row {
    private final Map<String, Object> values; // key = column name

    public Row(Map<String, Object> values) {
        this.values = Collections.unmodifiableMap(new HashMap<>(values));
    }

    public Object get(String columnName) {
        if (!values.containsKey(columnName)) {
            throw new IllegalArgumentException("Column not present in row: " + columnName);
        }
        return values.get(columnName);
    }

    public Set<String> getColumnNames() {
        return values.keySet();
    }

    public Map<String, Object> getValues() {
        return values;
    }

    // Merge two rows (used for join). Prefixes are applied by caller.
    public static Row merge(Row left, Row right, String leftPrefix, String rightPrefix) {
        Map<String, Object> merged = new HashMap<>();
        for (Map.Entry<String, Object> e : left.getValues().entrySet()) {
            merged.put(leftPrefix + "." + e.getKey(), e.getValue());
        }
        for (Map.Entry<String, Object> e : right.getValues().entrySet()) {
            merged.put(rightPrefix + "." + e.getKey(), e.getValue());
        }
        return new Row(merged);
    }
}

public class Table {
    private final Schema schema;
    private final List<Row> rows;

    public Table(Schema schema, List<Row> rows) {
        this.schema = Objects.requireNonNull(schema);
        this.rows = Collections.unmodifiableList(new ArrayList<>(rows));
    }

    public Schema getSchema() {
        return schema;
    }

    public List<Row> getRows() {
        return rows;
    }
}

public interface DataSource {
    Table getTable(String name);
}

public class InMemoryDataSource implements DataSource {
    private final Map<String, Table> tables = new HashMap<>();

    public void addTable(String name, Table table) {
        if (tables.put(name, table) != null) {
            throw new IllegalArgumentException("Table already exists: " + name);
        }
    }

    @Override
    public Table getTable(String name) {
        Table t = tables.get(name);
        if (t == null) {
            throw new IllegalArgumentException("Table not found in data source: " + name);
        }
        return t;
    }
}
