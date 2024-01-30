package bookmarks.io;

import bookmarks.data.Dao;

import java.io.InputStream;

interface Importer {
	void importAll(Dao dao, InputStream in);
}
