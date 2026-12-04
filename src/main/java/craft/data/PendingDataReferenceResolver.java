package craft.data;

import java.util.Objects;

/**
 * Default {@link DataReferenceResolver} used until the original CRAFT {@code DataReferenceIdentifier}
 * target syntax is confirmed from proprietary reference workbooks or {@code CraftDataTable.java}.
 *
 * <p>Literal values pass through untouched. Any cell beginning with {@code DataReferenceIdentifier}
 * (e.g. {@code #SharedValue}) fails explicitly via {@link UnresolvedDataReferenceException} rather
 * than silently substituting arbitrary or empty data.
 */
public final class PendingDataReferenceResolver implements DataReferenceResolver {

    @Override
    public String resolve(String rawValue, DataReferenceContext context) {
        Objects.requireNonNull(context, "context must not be null");
        if (!isReference(rawValue, context.identifier())) {
            return rawValue;
        }
        throw new UnresolvedDataReferenceException(
                rawValue,
                context,
                "Original CRAFT DataReferenceIdentifier ('" + context.identifier()
                        + "') target syntax is pending confirmation; provide a configured DataReferenceResolver or literal value.");
    }
}
