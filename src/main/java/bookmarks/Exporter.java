package bookmarks;

import java.io.Writer;
import java.util.Optional;

interface Exporter {
	/** Export all topics, or just one */
	void exportTopics(Dao dao, Writer out, Optional<Topic> topic);
}
