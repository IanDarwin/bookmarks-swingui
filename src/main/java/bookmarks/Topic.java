package bookmarks;

/** One Topic or Subject in the Bookmarks data.
 * toString() override needed for use in JList
 */
public record Topic(int id,
					String name, String description) {
	@Override
	public String toString() {
		return description;
	}

	public Topic with(String key, String description) {
		return new Topic(this.id(), key, description);
	}
}
