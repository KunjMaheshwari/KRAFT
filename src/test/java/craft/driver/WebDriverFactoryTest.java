package craft.driver;

import craft.config.Settings;
import craft.execution.model.RunManagerEntry;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;
import org.openqa.selenium.WebDriverException;

import java.nio.file.Path;
import java.util.Properties;

import static org.junit.jupiter.api.Assertions.*;

class WebDriverFactoryTest {
    @Test void respectsGridModeOverridesAndFailsClearlyWhenGridIsUnavailable(@TempDir Path temp) {
        Properties properties=new Properties();
        properties.setProperty("ProjectName","test");properties.setProperty("DefaultDatasheet","General_Data");
        properties.setProperty("Approach","KeywordDriven");properties.setProperty("DefaultBrowser","Chrome");
        properties.setProperty("DefaultExecutionMode","LOCAL");properties.setProperty("ObjectSyncTimeout","10");
        properties.setProperty("PageLoadTimeout","5");properties.setProperty("RunConfiguration","test");
        properties.setProperty("GridExecution","True");properties.setProperty("RemoteUrl","http://127.0.0.1:1/wd/hub");
        properties.setProperty("GridConnectTimeout","1");properties.setProperty("GridReadTimeout","1");
        Settings settings=Settings.fromProperties(properties);settings.validate();
        WebDriverFactory factory=new WebDriverFactory(settings);
        RunManagerEntry inherited=RunManagerEntry.builder().sourceRowNumber(2).testScenario("Demo").testCase("Case")
                .execute(true,"Yes").build();
        RunManagerEntry local=RunManagerEntry.builder().sourceRowNumber(3).testScenario("Demo").testCase("Local")
                .execute(true,"Yes").executionMode("LOCAL").build();
        assertTrue(factory.isGridExecution(inherited));
        assertFalse(factory.isGridExecution(local));
        WebDriverException failure=assertThrows(WebDriverException.class,()->factory.create(inherited,temp.resolve("downloads")));
        assertNotNull(failure.getMessage());
    }
}
