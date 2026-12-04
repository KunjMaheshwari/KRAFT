package craft.execution;

/**
 * Signals missing or invalid Run Manager workbooks, worksheets, mandatory columns, or row values.
 */
public final class RunManagerException extends RuntimeException {
    public RunManagerException(String message) {
        super(message);
    }

    public RunManagerException(String message, Throwable cause) {
        super(message, cause);
    }
}
