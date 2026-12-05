package craft.data;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;

import static org.junit.jupiter.api.Assertions.*;

class ExternalDataReferenceTest {
    @Test void resolvesMultipleExactReferencesButNeverInterpolatesLiteralText(@TempDir Path dir)throws Exception{
        Path p=dir.resolve("references.properties");Files.writeString(p,"BaseUrl=https://demo.invalid\nUser=demo-user\nEmpty=   \n");
        var resolver=new CompositeDataReferenceResolver(List.of(new PropertiesDataReferenceProvider(p)));
        var ctx=new DataReferenceResolver.DataReferenceContext(dir.resolve("x.xlsx"),"General_Data","TC_1","URL", "#");
        assertEquals("https://demo.invalid",resolver.resolve("#BaseUrl",ctx));
        assertEquals("demo-user",resolver.resolve("#User",ctx));
        assertEquals("prefix #BaseUrl",resolver.resolve("prefix #BaseUrl",ctx));
        assertEquals("plain literal",resolver.resolve("plain literal",ctx));
        assertThrows(UnresolvedDataReferenceException.class,()->resolver.resolve("#Missing",ctx));
        assertThrows(UnresolvedDataReferenceException.class,()->resolver.resolve("#",ctx));
        assertThrows(UnresolvedDataReferenceException.class,()->resolver.resolve("#Empty",ctx));
    }
    @Test void missingExternalFileProducesUnresolvedReferenceInsteadOfInventedValue(@TempDir Path dir){
        var resolver=new CompositeDataReferenceResolver(List.of(new PropertiesDataReferenceProvider(dir.resolve("missing.properties"))));
        var ctx=new DataReferenceResolver.DataReferenceContext(dir.resolve("x.xlsx"),"General_Data","TC_1","Username","#");
        assertThrows(UnresolvedDataReferenceException.class,()->resolver.resolve("#Cred",ctx));
    }
}
