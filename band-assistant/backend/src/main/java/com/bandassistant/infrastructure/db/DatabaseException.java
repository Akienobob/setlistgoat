package com.bandassistant.infrastructure.db;

/**
 * Unchecked wrapper for {@link java.sql.SQLException}.
 * Keeps repository interfaces clean while preserving the original cause.
 */
public class DatabaseException extends RuntimeException {
    public DatabaseException(String message) { super(message); }
    public DatabaseException(String message, Throwable cause) { super(message, cause); }
}
