package craft.driver;

import com.sun.net.httpserver.HttpServer;
import craft.config.Settings;
import craft.execution.model.RunManagerEntry;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;
import org.junit.jupiter.api.condition.EnabledIfSystemProperty;
import org.openqa.selenium.OutputType;
import org.openqa.selenium.TakesScreenshot;
import org.openqa.selenium.WebDriver;
import org.openqa.selenium.WebDriverException;
import org.openqa.selenium.HasDownloads;
import org.openqa.selenium.remote.RemoteWebDriver;

import java.net.InetSocketAddress;
import java.nio.file.Files;
import java.nio.file.Path;
import java.time.Duration;
import java.util.ArrayList;
import java.util.List;
import java.util.Properties;
import java.util.Set;
import java.util.concurrent.Callable;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.Future;
import java.util.concurrent.TimeUnit;

import static org.junit.jupiter.api.Assertions.*;
import static org.junit.jupiter.api.Assumptions.assumeTrue;

/** Real RemoteWebDriver checks. Run only with -Pgrid-integration and an explicitly configured Grid URL. */
@EnabledIfSystemProperty(named="craft.grid.integration",matches="true")
class RemoteGridIntegrationTest {
    @Test void negotiatesRealBrowserCapabilitiesCapturesScreenshotAndClosesSessions(@TempDir Path temp) {
        String url=gridUrl();
        List<String> browsers=List.of(System.getenv().getOrDefault("CRAFT_GRID_BROWSERS","Chrome,Firefox").split(","));
        for(String configured:browsers){String browser=configured.trim();if(browser.isEmpty())continue;
            WebDriver driver=new WebDriverFactory(settings(url)).create(entry(browser),temp.resolve(browser));
            assertInstanceOf(RemoteWebDriver.class,driver);
            RemoteWebDriver remote=(RemoteWebDriver)driver;
            String session=remote.getSessionId().toString();assertFalse(session.isBlank());
            assertEquals(browser.toLowerCase(),remote.getCapabilities().getBrowserName().toLowerCase());
            remote.get("data:text/html,<title>remote-grid</title><h1>grid</h1>");
            assertEquals("remote-grid",remote.getTitle());
            assertTrue(((TakesScreenshot)remote).getScreenshotAs(OutputType.BYTES).length>0);
            remote.quit();
            assertThrows(WebDriverException.class,remote::getTitle,"quit must invalidate the remote session");
        }
    }

    @Test void createsTwoIndependentChromeSessionsConcurrently(@TempDir Path temp)throws Exception{
        String url=gridUrl();ExecutorService pool=Executors.newFixedThreadPool(2);CountDownLatch created=new CountDownLatch(2);
        try{
            Callable<String> task=()->{WebDriver driver=null;try{
                driver=new WebDriverFactory(settings(url)).create(entry("Chrome"),temp.resolve(Thread.currentThread().getName()));
                String id=((RemoteWebDriver)driver).getSessionId().toString();created.countDown();
                assertTrue(created.await(35,TimeUnit.SECONDS),"Grid did not provide two simultaneous Chrome slots");return id;
            }finally{if(driver!=null)driver.quit();}};
            Future<String> first=pool.submit(task),second=pool.submit(task);
            String a=first.get(90,TimeUnit.SECONDS),b=second.get(90,TimeUnit.SECONDS);assertNotEquals(a,b);
        }finally{pool.shutdownNow();assertTrue(pool.awaitTermination(10,TimeUnit.SECONDS));}
    }

    @Test void retrievesNodeDownloadIntoLocalArtifactDirectory(@TempDir Path temp)throws Exception{
        String url=gridUrl();byte[] payload="KRAFT managed Grid download".getBytes(java.nio.charset.StandardCharsets.UTF_8);
        HttpServer server=HttpServer.create(new InetSocketAddress("0.0.0.0",0),0);
        server.createContext("/fixture.txt",exchange->{exchange.getResponseHeaders().add("Content-Type","application/octet-stream");exchange.getResponseHeaders().add("Content-Disposition","attachment; filename=fixture.txt");exchange.sendResponseHeaders(200,payload.length);exchange.getResponseBody().write(payload);exchange.close();});
        server.start();WebDriver driver=null;
        try{
            driver=new WebDriverFactory(settings(url)).create(entry("Chrome"),temp.resolve("downloads"));
            assertInstanceOf(RemoteWebDriver.class,driver);assertInstanceOf(HasDownloads.class,driver);
            String host=System.getenv().getOrDefault("CRAFT_GRID_TEST_DOWNLOAD_HOST","host.docker.internal");
            driver.get("http://"+host+":"+server.getAddress().getPort()+"/fixture.txt");
            HasDownloads downloads=(HasDownloads)driver;String file=awaitDownload(downloads,"fixture.txt",Duration.ofSeconds(25));
            Path localDirectory=temp.resolve("downloads");Files.createDirectories(localDirectory);
            downloads.downloadFile(file,localDirectory);Path local=localDirectory.resolve(file);
            assertArrayEquals(payload,Files.readAllBytes(local));downloads.deleteDownloadableFiles();
        }finally{if(driver!=null)driver.quit();server.stop(0);}
    }

    private static String awaitDownload(HasDownloads downloads,String expected,Duration timeout)throws Exception{
        long deadline=System.nanoTime()+timeout.toNanos();
        do{List<String> files=downloads.getDownloadedFiles().stream().map(HasDownloads.DownloadedFile::getName).toList();if(files.contains(expected))return expected;Thread.sleep(250);}
        while(System.nanoTime()<deadline);
        throw new AssertionError("Grid did not expose managed download '"+expected+"' before timeout");
    }
    private static String gridUrl(){String url=System.getenv("CRAFT_GRID_URL");assumeTrue(url!=null&&!url.isBlank(),"Set CRAFT_GRID_URL and run with -Pgrid-integration to enable real Grid validation");return url;}
    private static RunManagerEntry entry(String browser){return RunManagerEntry.builder().sourceRowNumber(2).testScenario("GRID_TEST").testCase("REMOTE_"+browser)
            .execute(true,"Yes").browser(browser).executionMode("GRID").build();}
    private static Settings settings(String url){Properties p=new Properties();p.setProperty("ProjectName","grid-test");p.setProperty("DefaultDatasheet","General_Data");
        p.setProperty("Approach","KeywordDriven");p.setProperty("DefaultBrowser","Chrome");p.setProperty("DefaultExecutionMode","GRID");
        p.setProperty("ObjectSyncTimeout","10");p.setProperty("PageLoadTimeout","45");p.setProperty("RunConfiguration","Regen");
        p.setProperty("GridExecution","True");p.setProperty("RemoteUrl",url);p.setProperty("DefaultPlatform","Linux");
        p.setProperty("Headless","True");p.setProperty("GridConnectTimeout","10");p.setProperty("GridReadTimeout","60");
        Settings settings=Settings.fromProperties(p);settings.validate();return settings;}
}
