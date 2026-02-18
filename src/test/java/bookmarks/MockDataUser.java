package bookmarks;

import bookmarks.model.Bookmark;
import bookmarks.model.Topic;

/**
 * Convenient way of providing pre-made bookmark into tests that need one.
 */
public interface MockDataUser {
    Topic aTopic = new Topic("NoTopic", "Random topic");
    String aBookmarkTitle = "Mumble";
	String mockURL = "http://no.such.file";

    Bookmark aBookmark = new Bookmark(0,
            aTopic,
            aBookmarkTitle,
            mockURL);
}

