package bookmarks;

import java.io.*;
import java.util.*;

class HtmlExporter implements Exporter {

	public static void main(String[] args) throws Exception {
		String file = "bookmarks.html";
		List<Topic> topicList = new ArrayList<>();
		Dao dao = new ShellScriptDao(topicList);
		new HtmlExporter().exportAll(dao, new FileWriter(file));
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
		for (Topic t : topics) {
			System.out.println(t.description());
			pout.printf("<li><h1>%s</h1>\n", t.description());
			var bml = dao.bookmarks(t.name());
			for (Bookmark bm : bml) {
				pout.printf("<dt><a href='%s'>%s</a></dt>\n", bm.url(), bm.title());
			}
		}
		pout.println("""
				</ul>
				</body>
				</html>
				""");
		pout.flush();
	}
}
