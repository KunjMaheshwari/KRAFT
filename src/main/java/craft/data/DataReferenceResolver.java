package craft.data;

import java.nio.file.Path;

/**
 * Extensible strategy for resolving indirect test-data references prefixed with
 * {@code DataReferenceIdentifier} (observed as {@code #} in {@code Global Settings.properties}).
 *
 * <p>Evidence Note ({@code OBSERVED} / {@code UNKNOWN}): While {@code DataReferenceIdentifier=#} is
 * present in {@code Global Settings.properties}, the visible rows of {@code REGNALL.xlsx} do not
 * contain {@code #}-prefixed tokens, so the exact original lookup target (e.g. a {@code Common_Testdata}
 * worksheet vs. external {@code Test Data/} file) remains pending original source confirmation.
 */
@FunctionalInterface
public interface DataReferenceResolver {

    /**
     * Contextual metadata describing where a reference token was encountered.
     */
    record DataReferenceContext(
            Path workbookPath,
            String sheetName,
            String tcId,
            String columnName,
            String identifier) {}

    /**
     * Determines whether {@code rawValue} begins with the configured reference {@code identifier}.
     */
    default boolean isReference(String rawValue, String identifier) {
        if (rawValue == null || rawValue.isEmpty() || identifier == null || identifier.isEmpty()) {
            return false;
        }
        return rawValue.startsWith(identifier) && rawValue.length() > identifier.length();
    }

    /**
     * Resolves a reference value or returns literal values unchanged.
     *
     * @throws UnresolvedDataReferenceException if {@code rawValue} is a reference that cannot be resolved
     */
    String resolve(String rawValue, DataReferenceContext context);
}
