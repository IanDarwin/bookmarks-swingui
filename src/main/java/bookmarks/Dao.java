package bookmarks;

import java.util.*;

interface Dao {
	List<Topic> topics();
	void addTopic(Topic nt);
	void updateTopic(Topic et);
	void removeTopic(Topic rmt);
	List<Bookmark> bookmarks(String topic);
	void addBookmark(Bookmark nb);
	void updateBookmark(Bookmark eb);
	void removeBookmark(Bookmark rmb);
}
