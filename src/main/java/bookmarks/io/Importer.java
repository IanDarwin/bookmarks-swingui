package bookmarks.io;

import bookmarks.data.Dao;

import java.io.InputStream;

interface Importer {
	int importAll(Dao dao, InputStream in);
}
