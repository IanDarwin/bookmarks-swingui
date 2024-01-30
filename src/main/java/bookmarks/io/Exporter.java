package bookmarks.io;

import bookmarks.data.Dao;
import bookmarks.model.Topic;

import java.io.Writer;
import java.util.Optional;

interface Exporter {
	/** Export all topics, or just one */
	void exportTopics(Dao dao, Writer out, Optional<Topic> topic);
}
