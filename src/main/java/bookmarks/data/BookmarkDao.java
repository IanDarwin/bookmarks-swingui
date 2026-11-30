package bookmarks.data;

import bookmarks.model.Bookmark;
import bookmarks.model.Topic;

import java.util.*;

public interface BookmarkDao {
	/** Returns a *sorted* list of bookmarks for the given topic */
	List<Bookmark> findBookmarksInTopic(String topicName);
	List<Bookmark> findBookmarksInTopic(Topic topic);
	void addBookmark(Bookmark newBookmark);
	void updateBookmark(Bookmark existingBookmark);
	void removeBookmark(Bookmark removableBookmark);
	List<Bookmark> findBookmarksByText(String text);
	List<Bookmark> findBookmarksByTextInTopic(String text, String topic_id);
}
