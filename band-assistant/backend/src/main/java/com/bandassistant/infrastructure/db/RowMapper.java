package com.bandassistant.infrastructure.db;

import java.sql.ResultSet;
import java.sql.SQLException;

/**
 * Maps a single row of a {@link ResultSet} to a domain object.
 *
 * @param <T> the target domain type
 */
@FunctionalInterface
public interface RowMapper<T> {
    T map(ResultSet rs) throws SQLException;
}
