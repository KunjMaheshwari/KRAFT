package craft.data;

/**
 * Signals workbook I/O errors, missing sheets/headers/test cases, or malformed datasheet structures.
 */
public class DataTableException extends RuntimeException {
    public DataTableException(String message) {
        super(message);
    }

    public DataTableException(String message, Throwable cause) {
        super(message, cause);
    }
}
