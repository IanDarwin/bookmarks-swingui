package bookmarks.model;

/**
 * One Bookmark in the bookmarks data
 * toString() override needed for use in JList
 */
public record Bookmark(int id, Topic topic, String title, String url) {
	@Override
	public String toString() {
		return title;
	}
	/** Reconstruct a Bookmark, preserving only its ID property */
	public Bookmark with(Topic topic, String title, String url) {
		return new Bookmark(id, topic, title, url);
	}
	/** Reconstruct a Bookmark with only its Topic changed */
	public Bookmark with(Topic topic) {
		return with(topic, title, url);
	}
	/** Whole thing */
	public String toDebugString() {
		return String.format("Bookmark[(]%d, %s, %s, %s]",
				id, topic, title, url);
	}
}
