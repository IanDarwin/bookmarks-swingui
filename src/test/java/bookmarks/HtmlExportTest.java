package bookmarks;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import java.io.CharArrayWriter;
import java.io.Writer;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.assertTrue;

public class HtmlExportTest {

    private MockDao dao;
    private Writer out;
    private final Topic aTopic = new Topic(0, "NoTopic", "Random topic");
    private final String aBookmarkTitle = "Mumble";
	private final String mockURL = "http://no.such.file";

    private Bookmark aBookmark = new Bookmark(0,
            aTopic,
            aBookmarkTitle,
            mockURL);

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
