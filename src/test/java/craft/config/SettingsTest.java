package craft.config;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Map;
import java.util.OptionalInt;
import java.util.OptionalLong;
import java.util.Properties;

import static org.junit.jupiter.api.Assertions.*;

class SettingsTest {

    private static final Path PROJECT_ROOT = Path.of(".").toAbsolutePath().normalize();

    @Test
    void loadsAndValidatesWorkspaceGlobalSettings() {
        Settings settings = Settings.loadAndValidateFromRoot(PROJECT_ROOT);

        assertEquals("Regen", settings.general().projectName());
        assertEquals("General_Data", settings.general().defaultDatasheet());
        assertEquals("#", settings.general().dataReferenceIdentifier());
        assertEquals("MMM-dd-yyyy hh:mm:ss a z", settings.general().dateFormatString().orElseThrow());
        assertEquals("KeywordDriven", settings.frameworkApproach().approach());

        // Exact property casing preserved (including lowercase 'e' on edgeDriverPath)
        assertEquals("BrowserDrivers/chromedriver", settings.browser().chromeDriverPath().orElseThrow());
        assertEquals("BrowserDrivers/geckodriver", settings.browser().geckoDriverPath().orElseThrow());
        assertEquals("BrowserDrivers/msedgedriver", settings.browser().edgeDriverPath().orElseThrow());
        assertTrue(settings.browser().internetExplorerDriverPath().isEmpty());
        assertTrue(settings.browser().phantomJsPath().isEmpty());
        assertFalse(settings.browser().headless());
        assertFalse(settings.browser().incognitoMode());

        assertFalse(settings.proxy().proxyRequired());
        assertTrue(settings.proxy().proxyHost().isEmpty());
        assertEquals(OptionalInt.empty(), settings.proxy().proxyPort());

        assertFalse(settings.authentication().proxyAuthenticationRequired());
        assertTrue(settings.authentication().username().isEmpty());
        assertTrue(settings.authentication().password().isEmpty());

        assertEquals("LOCAL", settings.execution().defaultExecutionMode());
        assertEquals("NEXT_ITERATION", settings.execution().onError());
        assertEquals(10, settings.execution().objectSyncTimeout());
        assertEquals(60, settings.execution().pageLoadTimeout());
        assertEquals("QA", settings.execution().executionEnvironment().orElseThrow());
        assertEquals("Regression", settings.execution().executionType().orElseThrow());
        assertEquals("Automation Team", settings.execution().executedBy().orElseThrow());
        assertEquals(0, settings.execution().failedCount());

        assertEquals("Regen", settings.allocator().runConfiguration());
        assertEquals(1, settings.allocator().numberOfThreads());

        assertFalse(settings.remoteGrid().gridExecution());
        assertEquals("http://localhost:4444/wd/hub", settings.remoteGrid().remoteUrl().orElseThrow());
        assertEquals("WINDOWS", settings.remoteGrid().defaultPlatform());

        assertEquals(4, settings.reporting().logLevel());
        assertEquals("test-output", settings.reporting().testNgReportPath());
        assertTrue(settings.reporting().htmlReport());
        assertFalse(settings.reporting().excelReport());
        assertTrue(settings.reporting().takeScreenshotFailedStep());
        assertTrue(settings.reporting().takeScreenshotPassedStep());
        assertEquals("CUSTOM", settings.reporting().reportsTheme());

        assertFalse(settings.alm().uploadToAlm());
        assertEquals("AUTOMATION", settings.alm().almDomain().orElseThrow());
        assertEquals("Automation_DEV_Workspace", settings.alm().almProject().orElseThrow());
        assertFalse(settings.jenkins().jenkinsEmailTrigger());
        assertFalse(settings.jira().uploadToJira());
    }

    @Test
    void throwsMeaningfulErrorWhenPropertiesFileMissing(@TempDir Path tempDir) {
        Path missing = tempDir.resolve("Global Settings.properties");
        ConfigurationException ex = assertThrows(ConfigurationException.class, () -> Settings.load(missing));
        assertTrue(ex.getMessage().contains("not found"));
        assertTrue(ex.getMessage().contains(missing.toString()));
    }

    @Test
    void handlesMissingOptionalPropertiesGracefully() {
        Properties props = minimalValidProperties();
        Settings settings = Settings.fromProperties(props);
        settings.validate();

        assertEquals("fallbackVal", settings.getString("NonExistentKey", "fallbackVal"));
        assertTrue(settings.getOptionalString("NonExistentKey").isEmpty());
        assertEquals(42, settings.getInt("MissingInt", 42));
        assertEquals(OptionalInt.empty(), settings.getOptionalInt("MissingInt"));
        assertEquals(999L, settings.getLong("MissingLong", 999L));
        assertEquals(OptionalLong.empty(), settings.getOptionalLong("MissingLong"));
        assertTrue(settings.getBoolean("MissingBool", true));
        assertTrue(settings.getOptionalBoolean("MissingBool").isEmpty());
    }

    @Test
    void rejectsInvalidIntegerAndLongValues() {
        Properties props = minimalValidProperties();
        props.setProperty("ObjectSyncTimeout", "not-an-int");
        props.setProperty("CustomLongTimeout", "123abc");

        Settings settings = Settings.fromProperties(props);

        ConfigurationException intEx = assertThrows(ConfigurationException.class,
                () -> settings.getInt("ObjectSyncTimeout", 10));
        assertTrue(intEx.getMessage().contains("ObjectSyncTimeout"));
        assertTrue(intEx.getMessage().contains("not-an-int"));

        ConfigurationException longEx = assertThrows(ConfigurationException.class,
                () -> settings.getLong("CustomLongTimeout", 100L));
        assertTrue(longEx.getMessage().contains("CustomLongTimeout"));
    }

    @Test
    void parsesValidBooleansAndRejectsInvalidBooleanStrings() {
        Properties props = minimalValidProperties();
        props.setProperty("HtmlReport", "True");
        props.setProperty("ExcelReport", "FALSE");
        props.setProperty("Headless", "Yes"); // Invalid boolean token in Global Settings

        Settings settings = Settings.fromProperties(props);
        assertTrue(settings.getBoolean("HtmlReport", false));
        assertFalse(settings.getBoolean("ExcelReport", true));

        ConfigurationException ex = assertThrows(ConfigurationException.class,
                () -> settings.getBoolean("Headless", false));
        assertTrue(ex.getMessage().contains("Headless"));
        assertTrue(ex.getMessage().contains("Expected 'True' or 'False'"));
    }

    @Test
    void supportsEnvironmentVariableOverridesAndRedactsSecrets() {
        Properties props = minimalValidProperties();
        props.setProperty("Username", "file_user");
        props.setProperty("Password", "file_secret");
        props.setProperty("ALM_UserId", "");
        props.setProperty("ALM_UserPassword", "");

        Map<String, String> env = Map.of(
                "CRAFT_USERNAME", "env_ntlm_user",
                "CRAFT_PASSWORD", "super_secret_pw_123",
                "CRAFT_ALM_USER_ID", "alm_svc_account",
                "CRAFT_ALM_USER_PASSWORD", "alm_top_secret_456",
                "CRAFT_DOMAIN", "CORP_DOMAIN"
        );

        Settings settings = Settings.fromProperties(props, env::get);

        assertEquals("env_ntlm_user", settings.authentication().username().orElseThrow());
        assertEquals("super_secret_pw_123", settings.authentication().password().orElseThrow());
        assertEquals("CORP_DOMAIN", settings.authentication().domain().orElseThrow());
        assertEquals("alm_svc_account", settings.alm().almUserId().orElseThrow());
        assertEquals("alm_top_secret_456", settings.alm().almUserPassword().orElseThrow());

        // Ensure toString() never leaks sensitive values
        String authStr = settings.authentication().toString();
        assertFalse(authStr.contains("super_secret_pw_123"));
        assertFalse(authStr.contains("env_ntlm_user"));
        assertTrue(authStr.contains("[REDACTED]"));

        String almStr = settings.alm().toString();
        assertFalse(almStr.contains("alm_top_secret_456"));
        assertFalse(almStr.contains("alm_svc_account"));
        assertTrue(almStr.contains("[REDACTED]"));
    }

    @Test void supportsCiOverridesForBrowserAndGridConfiguration() {
        Properties props=minimalValidProperties();
        props.setProperty("GridExecution","False");
        Map<String,String> env=Map.of("CRAFT_HEADLESS","true","CRAFT_DEFAULT_BROWSER","Firefox",
                "CRAFT_DEFAULT_EXECUTION_MODE","GRID","CRAFT_GRID_EXECUTION","true",
                "CRAFT_REMOTE_URL","http://grid.example:4444",
                "CRAFT_APPLICATION_URL","https://qa.example.invalid",
                "CRAFT_EXECUTION_ENVIRONMENT","QA",
                "CRAFT_ARTIFACT_RETENTION_DAYS","30");
        Settings settings=Settings.fromProperties(props,env::get);
        settings.validate();
        assertTrue(settings.browser().headless());
        assertEquals("Firefox",settings.browser().defaultBrowser());
        assertEquals("GRID",settings.execution().defaultExecutionMode());
        assertTrue(settings.remoteGrid().gridExecution());
        assertEquals("http://grid.example:4444",settings.remoteGrid().remoteUrl().orElseThrow());
        assertEquals("https://qa.example.invalid",settings.getString("ApplicationUrl", ""));
        assertEquals("QA",settings.execution().executionEnvironment().orElseThrow());
        assertEquals(30,settings.getInt("ArtifactRetentionDays",0));
    }

    @Test void rejectsNegativeArtifactRetention(@TempDir Path tempDir) throws IOException {
        Path file=tempDir.resolve("Global Settings.properties");
        Properties properties=minimalValidProperties();
        properties.setProperty("ArtifactRetentionDays","-1");
        try(var out=Files.newOutputStream(file)){properties.store(out,"test");}
        ConfigurationException error=assertThrows(ConfigurationException.class,()->Settings.loadAndValidateFromRoot(tempDir));
        assertTrue(error.validationErrors().stream().anyMatch(message->message.contains("ArtifactRetentionDays")));
    }

    @Test
    void validatesMandatoryPropertiesAndConditionalIntegrations(@TempDir Path tempDir) throws IOException {
        Path file = tempDir.resolve("Global Settings.properties");
        Files.writeString(file, """
                ProjectName=
                DefaultDatasheet=General_Data
                Approach=
                DefaultBrowser=Chrome
                DefaultExecutionMode=LOCAL
                ObjectSyncTimeout=0
                PageLoadTimeout=-10
                RunConfiguration=
                ProxyRequired=True
                isUploadtoALM=True
                """);

        Settings invalid = Settings.load(file, key -> null);
        ConfigurationException ex = assertThrows(ConfigurationException.class, invalid::validate);

        assertTrue(ex.validationErrors().stream().anyMatch(e -> e.contains("ProjectName")));
        assertTrue(ex.validationErrors().stream().anyMatch(e -> e.contains("Approach")));
        assertTrue(ex.validationErrors().stream().anyMatch(e -> e.contains("ObjectSyncTimeout")));
        assertTrue(ex.validationErrors().stream().anyMatch(e -> e.contains("PageLoadTimeout")));
        assertTrue(ex.validationErrors().stream().anyMatch(e -> e.contains("RunConfiguration")));
        assertTrue(ex.validationErrors().stream().anyMatch(e -> e.contains("ProxyHost")));
        assertTrue(ex.validationErrors().stream().anyMatch(e -> e.contains("ALM_Url")));
    }

    private static Properties minimalValidProperties() {
        Properties p = new Properties();
        p.setProperty("ProjectName", "Regen");
        p.setProperty("DefaultDatasheet", "General_Data");
        p.setProperty("Approach", "KeywordDriven");
        p.setProperty("DefaultBrowser", "Chrome");
        p.setProperty("DefaultExecutionMode", "LOCAL");
        p.setProperty("ObjectSyncTimeout", "10");
        p.setProperty("PageLoadTimeout", "60");
        p.setProperty("RunConfiguration", "Regen");
        return p;
    }
}
