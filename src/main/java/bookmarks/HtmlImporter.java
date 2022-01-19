package bookmarks;

import java.io.*;

import org.jsoup.*;
import org.jsoup.nodes.*;
import org.jsoup.select.Elements;

/**
 * Import the bookmarks from an HTML Bookmarks File
 */
public class HtmlImporter implements Importer {

	public void importAll(Dao dao, InputStream in) {
		// Can't use XML DOM API because the typical bookmarks export
		// doesn't even vaguely resemble well-formed XML. Use JSoup.
		try {
			Document doc = Jsoup.parse(in, "UTF-8", "file:///null");
			var dtd = doc.documentType();
			System.out.println(dtd);
			System.out.println("TITLE: " + doc.title());
			Element dt = doc.body().getElementsByTag("dt").first(); // inane wrapper
			Elements topicsList= dt.select("h3");
			for (Element topic : topicsList) {
				System.out.println("TOPIC: " + topic);
				Elements bookmarksList = topic.select("a");
				for (Element bookmark : bookmarksList) {
					System.out.printf("%s --> %s", 
						bookmark.attr("title"), bookmark.absUrl("href"));
				}
			}
		} catch (Exception e) {
			throw new RuntimeException("Import failed", e);
		}
	}
}
