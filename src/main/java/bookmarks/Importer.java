package bookmarks;

import java.io.InputStream;

interface Importer {
	void importAll(Dao dao, InputStream in);
}
