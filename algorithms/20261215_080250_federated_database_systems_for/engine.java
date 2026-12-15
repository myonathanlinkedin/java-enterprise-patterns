import java.util.*;

public class JoinCondition {
    private final String leftTable;
    private final String leftColumn;
    private final String rightTable;
    private final String rightColumn;

    public JoinCondition(String leftTable, String leftColumn, String rightTable, String rightColumn) {
        this.leftTable = Objects.requireNonNull(leftTable);
        this.leftColumn = Objects.requireNonNull(leftColumn);
        this.rightTable = Objects.requireNonNull(rightTable);
        this.rightColumn = Objects.requireNonNull(rightColumn);
    }

    public String getLeftTable() {
        return leftTable;
    }

    public String getLeftColumn() {
        return leftColumn;
    }

    public String getRightTable() {
        return rightTable;
    }

    public String getRightColumn() {
        return rightColumn;
    }
}

public class Query {
    private final List<String> selectColumns; // qualified as table.column or *
    private final List<String> fromTables;    // table names
    private final JoinCondition joinCondition; // nullable

    private Query(Builder builder) {
        this.selectColumns = Collections.unmodifiableList(new ArrayList<>(builder.selectColumns));
        this.fromTables = Collections.unmodifiableList(new ArrayList<>(builder.fromTables));
        this.joinCondition = builder.joinCondition;
    }

    public List<String> getSelectColumns() {
        return selectColumns;
    }

    public List<String> getFromTables() {
        return fromTables;
    }

    public JoinCondition getJoinCondition() {
        return joinCondition;
    }

    public static class Builder {
        private final List<String> selectColumns = new ArrayList<>();
        private final List<String> fromTables = new ArrayList<>();
        private JoinCondition joinCondition = null;

        public Builder select(String... cols) {
            Collections.addAll(this.selectColumns, cols);
            return this;
        }

        public Builder from(String... tables) {
            Collections.addAll(this.fromTables, tables);
            return this;
        }

        public Builder join(String leftTable, String leftColumn, String rightTable, String rightColumn) {
            this.joinCondition = new JoinCondition(leftTable, leftColumn, rightTable, rightColumn);
            return this;
        }

        public Query build() {
            if (fromTables.isEmpty()) {
                throw new IllegalStateException("FROM clause cannot be empty");
            }
            if (joinCondition != null && fromTables.size() != 2) {
                throw new IllegalStateException("Join requires exactly two tables in FROM");
            }
            return new Query(this);
        }
    }
}

public class FederatedEngine {
    // Mapping from table name to its owning DataSource
    private final Map<String, DataSource> tableToSource;

    public FederatedEngine(Map<String, DataSource> tableToSource) {
        this.tableToSource = new HashMap<>(tableToSource);
    }

    public Table execute(Query query) {
        List<String> from = query.getFromTables();
        if (from.size() == 1) {
            return executeSingleTable(query, from.get(0));
        } else {
            return executeJoin(query);
        }
    }

    private Table executeSingleTable(Query query, String tableName) {
        Table sourceTable = resolveTable(tableName);
        List<Row> projected = projectRows(sourceTable.getRows(), sourceTable.getSchema(), query.getSelectColumns(), tableName);
        Schema resultSchema = buildResultSchema(sourceTable.getSchema(), query.getSelectColumns(), tableName);
        return new Table(resultSchema, projected);
    }

    private Table executeJoin(Query query) {
        JoinCondition jc = query.getJoinCondition();
        if (jc == null) {
            throw new IllegalArgumentException("Join condition required for multi-table query");
        }
        Table left = resolveTable(jc.getLeftTable());
        Table right = resolveTable(jc.getRightTable());

        // Perform nested-loop join
        List<Row> joinedRows = new ArrayList<>();
        for (Row l : left.getRows()) {
            Object leftKey = l.get(jc.getLeftColumn());
            for (Row r : right.getRows()) {
                Object rightKey = r.get(jc.getRightColumn());
                if (Objects.equals(leftKey, rightKey)) {
                    Row merged = Row.merge(l, r, jc.getLeftTable(), jc.getRightTable());
                    joinedRows.add(merged);
                }
            }
        }

        // Build combined schema
        Schema combinedSchema = combineSchemas(left.getSchema(), right.getSchema(), jc.getLeftTable(), jc.getRightTable());

        // Projection
        List<Row> projected = projectRows(joinedRows, combinedSchema, query.getSelectColumns(), null);
        Schema resultSchema = buildResultSchema(combinedSchema, query.getSelectColumns(), null);
        return new Table(resultSchema, projected);
    }

    private Table resolveTable(String name) {
        DataSource ds = tableToSource.get(name);
        if (ds == null) {
            throw new IllegalArgumentException("No data source registered for table: " + name);
        }
        return ds.getTable(name);
    }

    private Schema combineSchemas(Schema left, Schema right, String leftPrefix, String rightPrefix) {
        List<Column> cols = new ArrayList<>();
        for (Column c : left.getColumns()) {
            cols.add(new Column(leftPrefix + "." + c.getName(), c.getType()));
        }
        for (Column c : right.getColumns()) {
            cols.add(new Column(rightPrefix + "." + c.getName(), c.getType()));
        }
        return new Schema(cols);
    }

    private List<Row> projectRows(List<Row> sourceRows, Schema sourceSchema, List<String> selectCols, String singleTableName) {
        List<String> effectiveSelect = resolveSelectColumns(selectCols, sourceSchema, singleTableName);
        List<Row> result = new ArrayList<>();
        for (Row r : sourceRows) {
            Map<String, Object> projected = new HashMap<>();
            for (String col : effectiveSelect) {
                projected.put(col, r.get(col));
            }
            result.add(new Row(projected));
        }
        return result;
    }

    private List<String> resolveSelectColumns(List<String> selectCols, Schema schema, String tableName) {
        // If select list is empty or contains "*", select all columns (qualified if needed)
        if (selectCols.isEmpty() || selectCols.contains("*")) {
            List<String> all = new ArrayList<>();
            for (Column c : schema.getColumns()) {
                if (tableName != null) {
                    all.add(tableName + "." + c.getName());
                } else {
                    all.add(c.getName());
                }
            }
            return all;
        }
        // Otherwise, ensure each column is qualified (if tableName provided) or already qualified
        List<String> resolved = new ArrayList<>();
        for (String col : selectCols) {
            if (col.contains(".")) {
                resolved.add(col);
            } else if (tableName != null) {
                resolved.add(tableName + "." + col);
            } else {
                resolved.add(col);
            }
        }
        return resolved;
    }

    private Schema buildResultSchema(Schema sourceSchema, List<String> selectCols, String tableName) {
        List<String> effectiveSelect = resolveSelectColumns(selectCols, sourceSchema, tableName);
        List<Column> cols = new ArrayList<>();
        for (String qualified : effectiveSelect) {
            // qualified format: maybe prefix.column
            String[] parts = qualified.split("\\.", 2);
            String colName = parts.length == 2 ? parts[1] : parts[0];
            // Find type from source schema (qualified name may include prefix)
            Column srcCol = null;
            for (Column c : sourceSchema.getColumns()) {
                String candidate = (tableName != null ? tableName + "." : "") + c.getName();
                if (candidate.equals(qualified)) {
                    srcCol = c;
                    break;
                }
                // also handle already qualified columns from combined schema
                if (c.getName().equals(qualified)) {
                    srcCol = c;
                    break;
                }
            }
            if (srcCol == null) {
                throw new IllegalArgumentException("Column not found for result schema: " + qualified);
            }
            cols.add(new Column(qualified, srcCol.getType()));
        }
        return new Schema(cols);
    }
}
