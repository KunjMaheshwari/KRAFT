package craft.business;

import craft.config.Settings;
import org.junit.jupiter.api.Test;

import java.util.Properties;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.*;

class MainKeywordRegistryTest {
    @Test void unknownKeywordFailsExplicitlyWithoutInteractingWithApplication() {
        Properties properties=new Properties();properties.setProperty("ObjectSyncTimeout","1");
        Main main=new Main(null,Settings.fromProperties(properties));
        UnsupportedOperationException error=assertThrows(UnsupportedOperationException.class,
                ()->main.execute("notRegistered",Map.of()));
        assertTrue(error.getMessage().contains("notRegistered"));
        assertTrue(error.getMessage().contains("no registered business component method"));
    }
}
