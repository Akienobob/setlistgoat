package com.bandassistant.infrastructure.db;

import javax.sql.DataSource;
import java.sql.*;
import java.time.Instant;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;

/**
 * Thin JDBC helper optimized for both Desktop and Android (SQLDroid).
 */
public class JdbcHelper {

    private final DataSource dataSource;

    public JdbcHelper(DataSource dataSource) {
        this.dataSource = dataSource;
    }

    public <T> List<T> query(String sql, RowMapper<T> mapper, Object... params) {
        try (var conn = dataSource.getConnection();
             var stmt = prepare(conn, sql, params);
             var rs   = stmt.executeQuery()) {

            var results = new ArrayList<T>();
            while (rs.next()) results.add(mapper.map(rs));
            return List.copyOf(results);

        } catch (SQLException e) {
            throw new DatabaseException("Query failed: " + sql, e);
        }
    }

    public <T> Optional<T> queryOne(String sql, RowMapper<T> mapper, Object... params) {
        var results = query(sql, mapper, params);
        return switch (results.size()) {
            case 0 -> Optional.empty();
            case 1 -> Optional.of(results.getFirst());
            default -> throw new DatabaseException(
                "Expected at most 1 row but got " + results.size() + " for: " + sql);
        };
    }

    /**
     * Executes an INSERT and returns the auto-generated primary key.
     * Uses last_insert_rowid() for maximum compatibility with Android SQLite drivers.
     */
    public long insert(String sql, Object... params) {
        try (var conn = dataSource.getConnection()) {
            // 1. Выполняем сам INSERT (без флагов, которые ломают SQLDroid)
            try (var stmt = conn.prepareStatement(sql)) {
                if (stmt == null) throw new DatabaseException("Driver returned null PreparedStatement");
                bindParams(stmt, params);
                stmt.executeUpdate();
            }

            // 2. Получаем ID последней созданной записи вручную
            try (var stmt = conn.prepareStatement("SELECT last_insert_rowid()");
                 var rs = stmt.executeQuery()) {
                if (rs.next()) return rs.getLong(1);
                throw new DatabaseException("Could not retrieve generated key");
            }

        } catch (SQLException e) {
            throw new DatabaseException("Insert failed: " + sql, e);
        }
    }

    public int update(String sql, Object... params) {
        try (var conn = dataSource.getConnection();
             var stmt = prepare(conn, sql, params)) {
            if (stmt == null) throw new DatabaseException("Driver returned null PreparedStatement");
            return stmt.executeUpdate();
        } catch (SQLException e) {
            throw new DatabaseException("Update failed: " + sql, e);
        }
    }

    public void execute(String sql) {
        try (var conn = dataSource.getConnection();
             var stmt = conn.createStatement()) {
            stmt.execute(sql);
        } catch (SQLException e) {
            throw new DatabaseException("Execute failed: " + sql, e);
        }
    }

    private PreparedStatement prepare(Connection conn, String sql, Object[] params) throws SQLException {
        var stmt = conn.prepareStatement(sql);
        if (stmt != null) {
            bindParams(stmt, params);
        }
        return stmt;
    }

    private void bindParams(PreparedStatement stmt, Object[] params) throws SQLException {
        for (int i = 0; i < params.length; i++) {
            Object param = params[i];
            int index = i + 1;
            
            if (param == null) {
                // VARCHAR - самый безопасный тип для NULL в SQLite/SQLDroid
                stmt.setNull(index, Types.VARCHAR);
            } else if (param instanceof Instant) {
                stmt.setLong(index, ((Instant) param).toEpochMilli());
            } else if (param instanceof LocalDate) {
                stmt.setString(index, param.toString());
            } else if (param instanceof Integer) {
                stmt.setInt(index, (Integer) param);
            } else if (param instanceof Long) {
                stmt.setLong(index, (Long) param);
            } else if (param instanceof String) {
                stmt.setString(index, (String) param);
            } else if (param instanceof Boolean) {
                stmt.setInt(index, (Boolean) param ? 1 : 0);
            } else {
                stmt.setObject(index, param);
            }
        }
    }
}
