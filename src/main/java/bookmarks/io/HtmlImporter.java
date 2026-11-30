package bookmarks.io;

import java.io.*;

import bookmarks.data.Dao;
import bookmarks.model.Bookmark;
import bookmarks.model.Topic;
import org.jsoup.*;
import org.jsoup.nodes.*;
import org.jsoup.select.Elements;

/**
 * Import the bookmarks from an HTML Bookmarks File
 */
public class HtmlImporter implements Importer {

	public static final String STANDARD_BOOKMARK_DTD_NAME = "netscape-bookmark-file-1";

	public int importAll(Dao dao, InputStream in) {
		// Can't use XML DOM API because the typical bookmarks export
		// doesn't even vaguely resemble well-formed XML. Use JSoup.
		try {
			Document doc = Jsoup.parse(in, "UTF-8", "file:///null");
			var dtd = doc.documentType();
			if (dtd == null) {
				throw new IllegalArgumentException("File has no DTD!");
			}
			String dtdName = dtd.name();
			if (!STANDARD_BOOKMARK_DTD_NAME.equalsIgnoreCase(dtdName)) {
				System.err.println("Warning: DTD  " + dtdName + " but expected " +
                        STANDARD_BOOKMARK_DTD_NAME);
			}

			// We only care about the H3 elements and the A elements, both of
			// which have (and are the only(?) tags that have) ADD_DATE in both
			// FireFox and Chrome export files.
			Elements tagsList = doc.getElementsByAttribute("add_date");
			Topic currTopic = null;
			boolean ignoreMode = false;
            int imports = 0;
			for (Element tag : tagsList) {
				var text = tag.text();
				switch(tag.tagName()) {
					case "h3":
						ignoreMode = (text.equals("Mozilla Firefox")
								|| text.equals("Bookmarks Toolbar")
								|| tag.baseUri().startsWith("place:"));
						if (ignoreMode)
							continue;
						for (Topic tx : dao.topics()) {
							if (tx.description().equals(text) || tx.id().equals(text)) {
								currTopic = tx;
								break;	// already present
							}
						}
						System.out.println("Topic " + currTopic);
						if (currTopic == null) {
							throw new IllegalArgumentException("Could not find topic for " + text);
						}
						break;
					case "a":
						if (ignoreMode)
							continue;
						var url = tag.attr("href");
						Bookmark nb = new Bookmark(0, currTopic, text, url);
						System.out.println("Bookmark " + nb);
						dao.addBookmark(nb);
                        ++imports;
						break;
					default:
						// empty
				}
			}
            return imports;
		} catch (Exception e) {
			throw new RuntimeException("Import failed", e);
		}
	}
}
