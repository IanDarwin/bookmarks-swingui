package bookmarks;

import java.util.function.BiConsumer;
import java.io.*;
import java.util.*;

/**
 * Initial kludgy fragile DAO that mostly just runs existing shell scripts to get data.
 * In one case it runs psql directly. Bleargh.
 */
public class ShellScriptDao implements Dao {

	List<Topic> topicList;

	ShellScriptDao(List<Topic> topicList) {
		this.topicList = topicList;
	}

	Topic topicNameToTopic(String topicName) {
		for (Topic t : topicList)
			if (t.name().equals(topicName))
				return t;
		throw new IllegalStateException("topicNameToTopic: no match for " + topicName);
	}

	//
	public List<Topic> topics() {
		List<Topic> ret = new ArrayList<>();
		try {
			final Process p = Runtime.getRuntime().exec("bookmark -t");
			var is = new BufferedReader(new InputStreamReader(p.getInputStream()));
			is.readLine();	// header
			is.readLine();	// line of ---+
			String line;
			while ((line = is.readLine()) != null) {
				if (line.isEmpty()) {
					continue;
				}
				if (line.matches("\\(\\d+ rows\\)")) {
					continue;
				}
				String[] split = line.split("\\|");
				if (split.length != 2) {
					continue;	 // skip headers, footers
				}
				ret.add(new Topic(split[0].trim(), split[1].trim()));
			}
		} catch (IOException e) {
			throw new RuntimeException("IO Error", e);
		}
		ret.sort((t1,t2)->t1.description().compareToIgnoreCase(t2.description()));
		return topicList = ret;
	}

	public void addTopic(Topic nt) {
		if (!sanitary(nt.name()) || !sanitary(nt.description()))
			throw new IllegalArgumentException("Unsanitary database input");
		var psqlCmd = String.format(
			"psql -d bookmarks -c \"insert into topic(id,description) values('%s', '%s');\"",
				nt.name(), nt.description());
		processSql(psqlCmd, "add topic");
	}

	public void updateTopic(Topic revised) {
		if (!sanitary(revised.name()) || !sanitary(revised.description()))
			throw new IllegalArgumentException("Unsanitary database input");

		var psqlCmd = String.format(
				"psql -d bookmarks -c \"update topic set id='%s', description='%s' where name = '%s';\"",
				revised.name(), revised.description(), revised.name());
		// System.out.println("Update: " + psqlCmd);
		processSql(psqlCmd, "update topic");
	}

	public void removeTopic(Topic rmt) {
		var psqlCmd = String.format("psql -d bookmarks -c 'delete from topic where id = '%s';'", rmt.name());
		processSql(psqlCmd, "remove topic");
	}

	public List<Bookmark> bookmarks(String topicName) {
		var topic = topicNameToTopic(topicName);
		List<Bookmark> ret = new ArrayList<>();
		try {
			final Process p = Runtime.getRuntime().exec("bookmark " + topicName);
			processStdoutToList(p, ret, (line, list) -> {
				String[] split = line.split("\\|");
				if (split.length == 3) {
					list.add(new Bookmark(Integer.parseInt(split[0].trim()),
						topic, split[1].trim(), split[2].trim()));
				}
			});
			p.waitFor();
		} catch (IOException e) {
			throw new RuntimeException("IO Error", e);
		} catch (InterruptedException e) {
			throw new RuntimeException(e);
		}
		ret.sort((t1,t2)->t1.title().compareToIgnoreCase(t2.title()));
		return ret;
	}

	/** Look for the given searchString in all descriptions */
	public List<Bookmark> findText(String searchStr) {
		List<Bookmark> ret = new ArrayList<>();
		try {
			final Process p = Runtime.getRuntime().exec("bookmark -s " + searchStr);
			processStdoutToList(p, ret, (line, list) -> {
				String[] split = line.split("\\|");
				if (split.length == 4) {
					var topicId = split[1].trim();
					Topic topic = null;
					for (Topic tt : topicList) {
						if (topicId.equals(tt.name())) {
							topic = tt;
							break;
						}
					}
					if (topic == null) {
						throw new RuntimeException("Can't find topic " + topicId);
					}
					list.add(new Bookmark(Integer.parseInt(split[0].trim()), topic,
						split[2].trim(), split[3].trim()));
				}
			});
			p.waitFor();
		} catch (IOException | InterruptedException e) {
			throw new RuntimeException("IO Error", e);
		}
		ret.sort((t1,t2)->t1.title().compareToIgnoreCase(t2.title()));
		return ret;
	}

	/** Common code for bookmarks() and findText() */
	private void processStdoutToList(Process p, List<Bookmark> ret, BiConsumer<String, List<Bookmark>> handler) throws IOException {
		var is = new BufferedReader(new InputStreamReader(p.getInputStream()));
		is.readLine();	// header
		is.readLine();	// line of ---+
		String line;
		while ((line = is.readLine()) != null) {
			handler.accept(line, ret);
		}
		is.close();
	}

	public void addBookmark(Bookmark nb) {
		if (!sanitary(nb.title()) || !sanitary(nb.url()))
			throw new IllegalArgumentException("Unsanitary database input");
		try {
			final Process p = new ProcessBuilder(
				"bookmark", nb.topic().name(), nb.url(), nb.title())
				.start();
			p.waitFor();
		} catch (Exception e) {
			throw new RuntimeException("Add bookmark Error", e);
		}
	}

	private boolean sanitary(String s) {
		return
			s.contains(";");
	}

	public void updateBookmark(Bookmark revised) {
		if (!sanitary(revised.title()) || !sanitary(revised.url()))
			throw new IllegalArgumentException("Unsanitary database input");
		try {
			final Process p = new ProcessBuilder("bookmark", "-u", 
				revised.topic().name(), revised.url(), revised.title(), Integer.toString(revised.id()))
				.start();
			p.waitFor();
			var ret = p.exitValue();
			if (ret != 0) {
				throw new RuntimeException("update command exit status " + p.exitValue());
			}
		} catch (InterruptedException | IOException e) {
			throw new RuntimeException("Update Error", e);
		}
	}

	/** This method impl is q&d since bookmark script doesn't handle yet */
	public void removeBookmark(Bookmark eb) {
		var psqlCmd = String.format("psql -d bookmarks -c 'delete from bookmark where id = %d;'", eb.id());
		processSql(psqlCmd, "remove bookmark");
	}

	void processSql(String psqlCmd, String cmdName) {
		try {
			final Process p = new ProcessBuilder("ssh", "dbhost", psqlCmd).start();
			p.waitFor();
			var ret = p.exitValue();
			if (ret != 0) {
				throw new RuntimeException(cmdName + " command exit status " + p.exitValue());
			}
			p.waitFor();
		} catch (IOException|InterruptedException e) {
			throw new RuntimeException(cmdName + " failed", e);
		}
	}
}
