package craft.data;

/**
 * Thrown when a datasheet cell begins with the configured {@code DataReferenceIdentifier} (e.g. {@code #})
 * and no confirmed reference resolution rule or target value is available.
 */
public final class UnresolvedDataReferenceException extends DataTableException {
    private final String referenceToken;
    private final DataReferenceResolver.DataReferenceContext context;

    public UnresolvedDataReferenceException(
            String referenceToken,
            DataReferenceResolver.DataReferenceContext context,
            String detail) {
        super("Cannot resolve data reference '" + referenceToken + "' in sheet '" + context.sheetName()
                + "', TC_ID='" + context.tcId() + "', column='" + context.columnName() + "': " + detail);
        this.referenceToken = referenceToken;
        this.context = context;
    }

    public String referenceToken() {
        return referenceToken;
    }

    public DataReferenceResolver.DataReferenceContext context() {
        return context;
    }
}
