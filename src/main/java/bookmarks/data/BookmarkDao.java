package bookmarks.data;

import bookmarks.model.Bookmark;

import java.util.*;

public interface BookmarkDao {
	/** Returns a *sorted* list of bookmarks for the given topic */
	List<Bookmark> bookmarks(String topic);
	void addBookmark(Bookmark nb);
	void updateBookmark(Bookmark eb);
	void removeBookmark(Bookmark rmb);
	List<Bookmark> findText(String topic);
}
