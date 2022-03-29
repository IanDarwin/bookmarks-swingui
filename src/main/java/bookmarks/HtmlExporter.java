package bookmarks;

import java.io.*;

class HtmlExporter implements Exporter {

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
	}
}
