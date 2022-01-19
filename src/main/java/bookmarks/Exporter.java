package bookmarks;

import java.io.Writer;

interface Exporter {
	void exportAll(Dao dao, Writer out);
}
