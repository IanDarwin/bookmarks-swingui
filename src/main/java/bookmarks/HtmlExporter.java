package bookmarks;

import java.io.*;
import java.time.LocalDate;
import java.util.*;
import java.util.logging.Logger;

class HtmlExporter implements Exporter {

	final static Logger log = Logger.getLogger("bookmarks");

	public static void main(String[] args) throws Exception {
		String file = "bookmarks.html";
		log.info("Writing bookmarks to " + file);
		List<Topic> topicList = new ArrayList<>();
		Dao dao = new ShellScriptDao(topicList);
		new HtmlExporter().exportAll(dao, new FileWriter(file));
		log.info("Done");
	}

	@Override
	public void exportAll(Dao dao, Writer out) {
		var pout = new PrintWriter(out);
		var topics = dao.topics();
		pout.println("""
				<!DOCTYPE NETSCAPE-Bookmark-file-1>
				<html>
				<head>
					<meta http-equiv="Content-Type" content="text/html; charset=UTF-8">
					<title>Bookmarks</title>
				</head>
				<body>
				<ul>
				""");
		printNavigator(pout);
		for (Topic t : topics) {
			log.info(t.description());
			pout.printf("<li><a name='%c'/><h1>%s</h1>\n", t.description().charAt(0), t.description());
			var bml = dao.bookmarks(t.name());
			for (Bookmark bm : bml) {
				pout.printf("<dt><a href='%s'>%s</a></dt>\n", bm.url(), bm.title());
			}
		}
		pout.printf("""
				</ul>
				<h6>Last updated %s</h6>
				</body>
				</html>
				""", LocalDate.now());
		pout.flush();
	}

	private void printNavigator(PrintWriter pout) {
		pout.println("<p>");
		for (char ch = 'A'; ch <= 'Z'; ch++) {
			pout.printf("<a href='#%c'>%c</a> ", ch, ch);
		}
		pout.println("</p>");
	}
}
