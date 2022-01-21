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
		// We only care about the H3 elements and the A elements, both of
		// which have (and only(?) these have ADD_DATE in both
		// FireFox and Chrome export files.
		try {
			Document doc = Jsoup.parse(in, "UTF-8", "file:///null");
			var dtd = doc.documentType();
			System.out.println(dtd);
			System.out.println("TITLE: " + doc.title());
			Elements tagsList = doc.getElementsByAttribute("add_date");
			for (Element tag : tagsList) {
				// System.out.println("FOUND: " + tag);
				switch(tag.tagName()) {
					case "h3":
						var text = tag.text();
						if (text.startsWith("place:"))
							break;
						System.out.println("Topic " + text);
						break;
					case "a":
						System.out.println("Anchor " + tag.text());
						break;
					default:
						// empty
				}
			}
		} catch (Exception e) {
			throw new RuntimeException("Import failed", e);
		}
	}
}
