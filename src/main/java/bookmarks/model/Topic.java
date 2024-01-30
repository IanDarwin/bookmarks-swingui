package bookmarks.model;

/** One Topic or Subject in the Bookmarks data.
 * toString() override needed for use in JList
 */
public record Topic(String name, String description) {
	@Override
	public String toString() {
		return description;
	}

	public Topic with(String key, String description) {
		return new Topic(key, description);
	}
}
