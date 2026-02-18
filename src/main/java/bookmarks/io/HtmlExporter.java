package bookmarks.io;

import bookmarks.data.JdbcDao;
import bookmarks.data.Dao;
import bookmarks.model.Bookmark;
import bookmarks.model.Topic;

import java.io.*;
import java.time.LocalDate;
import java.util.*;
import java.util.logging.Logger;

public class HtmlExporter implements Exporter {

	final static Logger log = Logger.getLogger("bookmarks");

	public static void main(String[] args) throws Exception {
		String file = "bookmarks.html";
		log.info("Writing bookmarks to " + file);
		Dao dao = new JdbcDao();
		var topics = dao.topics();
		HtmlExporter exporter = new HtmlExporter();
		Optional<Topic> topicOptional = Optional.empty();
		if (args.length == 1) {
			log.info("Args[0] = " + args[0]);
			for (Topic t : topics) {
				if (t.id().equals(args[0])) {
					topicOptional = Optional.of(t);
					break;
				}
			}
		}
		log.info("Starting, with topicOptional = " + topicOptional);
		exporter.exportTopics(dao, new FileWriter(file), topicOptional);
		log.info("Done");
	}

	@Override
	public void exportTopics(Dao dao, Writer out, Optional<Topic> topic) {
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
		if (topic.isPresent()) {
			exportTopic(dao, pout, topic.get());
		} else {
			printNavigator(pout);
			pout.printf("<h6>Last updated %s</h6>", LocalDate.now());
			for (Topic t : topics) {
				exportTopic(dao, pout, t);
			}
		}
		pout.printf("""
				</ul>
				</body>
				</html>
				""");
		pout.flush();
	}

	private void exportTopic(Dao dao, PrintWriter pout, Topic t) {
		log.info(t.description());
		pout.printf("<li><a id='%c'/><h1>%s</h1>\n", t.description().charAt(0), t.description());
		var bml = dao.findBookmarksInTopic(t.id());
		for (Bookmark bm : bml) {
			pout.printf("<dt><a href='%s'>%s</a></dt>\n", bm.url(), bm.title());
		}
	}

	private void printNavigator(PrintWriter pout) {
		pout.println("<p>");
		for (char ch = 'A'; ch <= 'Z'; ch++) {
			pout.printf("<a href='#%c'>%c</a> ", ch, ch);
		}
		pout.println("</p>");
	}
}
