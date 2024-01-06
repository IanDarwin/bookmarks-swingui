package bookmarks;

import java.util.*;

public interface Dao {
	/** Returns a *sorted* list of topics */
	List<Topic> topics();
	void addTopic(Topic nt);
	void updateTopic(Topic et);
	void removeTopic(Topic rmt);
	/** Returns a *sorted* list of bookmarks for the given topic */
	List<Bookmark> bookmarks(String topic);
	void addBookmark(Bookmark nb);
	void updateBookmark(Bookmark eb);
	void removeBookmark(Bookmark rmb);
	List<Bookmark> findText(String topic);
}
