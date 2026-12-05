package craft.data;

import java.util.List;
import java.util.Objects;

/** Exact-cell `#key` resolution over an ordered provider chain. Values are never interpolated into literals. */
public final class CompositeDataReferenceResolver implements DataReferenceResolver {
    private final List<DataReferenceProvider> providers;

    public CompositeDataReferenceResolver(List<DataReferenceProvider> providers) {
        this.providers = List.copyOf(Objects.requireNonNull(providers));
    }

    @Override public String resolve(String rawValue, DataReferenceContext context) {
        Objects.requireNonNull(context, "context must not be null");
        if (!isReference(rawValue, context.identifier())) return rawValue;
        String key = rawValue.trim().substring(context.identifier().length()).trim();
        if (key.isEmpty()) throw new UnresolvedDataReferenceException(rawValue, context, "Reference key is empty");
        for (DataReferenceProvider provider : providers) {
            var value = provider.find(key);
            if (value.isPresent()) return value.get();
        }
        throw new UnresolvedDataReferenceException(rawValue, context,
                "No configured provider contains key '" + key + "'. Exact-cell syntax is '" + context.identifier() + "<key>'.");
    }
}
