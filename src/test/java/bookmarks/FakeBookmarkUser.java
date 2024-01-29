package bookmarks;

/**
 * Convenient way of providing pre-made bookmark into tests that need one.
 */
public interface FakeBookmarkUser {
    Topic aTopic = new Topic("NoTopic", "Random topic");
    String aBookmarkTitle = "Mumble";
	String mockURL = "http://no.such.file";

    Bookmark aBookmark = new Bookmark(0,
            aTopic,
            aBookmarkTitle,
            mockURL);
}
