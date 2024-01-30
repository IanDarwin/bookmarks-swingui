package bookmarks;

import bookmarks.io.HtmlExporter;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import java.io.CharArrayWriter;
import java.io.Writer;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.assertTrue;

public class HtmlExportTest implements MockDataUser {

    private MockDao dao;
    private Writer out;

    @BeforeEach
    public void setup() {
        dao = new MockDao();
        out = new CharArrayWriter();
    }

    @Test
    public void testExport() {
        dao.addTopic(aTopic);
        dao.addBookmark(aBookmark);
        new HtmlExporter().exportTopics(dao, out, Optional.empty());
        String result = out.toString();
        // System.out.println("result = " + result);
        assertTrue(result.contains("<li><a name='R'/><h1>Random topic</h1>"));
        assertTrue(result.contains("<dt><a href='" + mockURL + "'>Mumble</a></dt>"));
    }
}
