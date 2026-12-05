package craft.execution;

/** Failure annotated with keyword and test-data context while preserving its original cause. */
public final class KeywordExecutionException extends RuntimeException {
    public KeywordExecutionException(String message,Throwable cause){super(message,cause);}
}
