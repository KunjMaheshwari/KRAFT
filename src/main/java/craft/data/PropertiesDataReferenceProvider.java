package craft.data;

import java.io.IOException;
import java.io.InputStream;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Objects;
import java.util.Optional;
import java.util.Properties;

/** Read-only external reference source backed by a Java properties file. */
public final class PropertiesDataReferenceProvider implements DataReferenceProvider {
    private final Path path;
    private final Properties values = new Properties();

    public PropertiesDataReferenceProvider(Path path) {
        this.path = Objects.requireNonNull(path).toAbsolutePath().normalize();
        if (Files.exists(this.path)) {
            try (InputStream input = Files.newInputStream(this.path)) { values.load(input); }
            catch (IOException e) { throw new DataTableException("Unable to read external test data file '" + this.path + "'", e); }
        }
    }
    @Override public Optional<String> find(String key) { return Optional.ofNullable(values.getProperty(key)).filter(v->!v.isBlank()); }
    public Path path() { return path; }
}
