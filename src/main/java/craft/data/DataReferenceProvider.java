package craft.data;

import java.util.Optional;

/** Resolves one named external value. Providers must return empty for keys they do not own. */
@FunctionalInterface
public interface DataReferenceProvider {
    Optional<String> find(String key);
}
