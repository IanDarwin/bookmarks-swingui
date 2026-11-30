package bookmarks;

import java.io.*;

import bookmarks.data.Dao;
import bookmarks.io.HtmlImporter;
import bookmarks.model.Topic;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import static org.junit.jupiter.api.Assertions.*;

public class HtmlImporterTest {

	Dao dao;

	@BeforeEach
	void setup() {
		dao = new MockDao();
	}

	@Test
	public void verifyMockDaoOnTopic() {
		Topic topic = new Topic("abc", "Alphabetology");
		dao.addTopic(topic);
		assertEquals(1, ((MockDao)dao).getTopicList().size(), "Add topic works");
		dao.removeTopic(topic);
		assertEquals(0, ((MockDao)dao).getTopicList().size(), "Remove topic works");
	}

	@Test
	public void testImport() {
		final Topic topic = new Topic("other", "Other Bookmarks");
		dao.addTopic(topic);
		new HtmlImporter().importAll(dao, new ByteArrayInputStream(bookmarksFF.getBytes()));
		System.out.println("Bookmarks in Topic " + topic);
		dao.findBookmarksInTopic("other").forEach(System.out::println);
	}

	/** Short sample exported from FireFox */
	String bookmarksFF = """
<!DOCTYPE NETSCAPE-Bookmark-file-1>
<!-- This is an automatically generated file.
     It will be read and overwritten.
     DO NOT EDIT! -->
<META HTTP-EQUIV="Content-Type" CONTENT="text/html; charset=UTF-8">
<TITLE>Bookmarks</TITLE>
<H1>Bookmarks Menu</H1>

<DL><p>
    <DT><H3 ADD_DATE="1628346477" LAST_MODIFIED="1641266080">Mozilla Firefox</H3>
    <DL><p>
    </DL><p>
    <DT><A HREF="place:parent=menu________&parent=unfiled_____&parent=toolbar_____&queryType=1&sort=12&maxResults=10&excludeQueries=1" ADD_DATE="1443883450" LAST_MODIFIED="1472685427">Recently Bookmarked</A>
    <DT><A HREF="place:type=6&sort=14&maxResults=10" ADD_DATE="1472685427" LAST_MODIFIED="1472685428">Recent Tags</A>
    <HR>
    <DT><H3 ADD_DATE="1443883450" LAST_MODIFIED="1641266091">Mozilla Firefox</H3>
    <DL><p>
        <DT><A HREF="https://www.mozilla.org/en-US/firefox/help/" ADD_DATE="1443883450" LAST_MODIFIED="1443883450" ICON_URI="fake-favicon-uri:https://www.mozilla.org/en-US/firefox/help/" >Help and Tutorials</A>
        <DT><A HREF="https://www.mozilla.org/en-US/firefox/customize/" ADD_DATE="1443883450" LAST_MODIFIED="1443883450" ICON_URI="fake-favicon-uri:https://www.mozilla.org/en-US/firefox/customize/" >Customize Firefox</A>
        <DT><A HREF="https://www.mozilla.org/en-US/about/" ADD_DATE="1443883450" LAST_MODIFIED="1443883450" ICON_URI="fake-favicon-uri:https://www.mozilla.org/en-US/about/" >About Us</A>
    </DL><p>
    <DT><H3 ADD_DATE="1629127235" LAST_MODIFIED="1641266091">Bookmarks Toolbar</H3>
    <DL><p>
    </DL><p>
    <DT><H3 ADD_DATE="1629127235" LAST_MODIFIED="1641266080">Other Bookmarks</H3>
    <DL><p>
        <DT><A HREF="https://darwinsys.com/" ADD_DATE="1443883450">DarwinSys</A>
        <DT><A HREF="https://javacookbook.org/" ADD_DATE="1443883450">Java Cookbook</A>
    </DL><p>
</DL>
""";
}
