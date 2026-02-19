package bookmarks.model;

/** One Topic aka Subject in the Bookmarks data.
 * toString() override needed for use in JList
 */
public record Topic(String id, String description) {
	@Override
	public String toString() {
		return description;
	}

	public Topic withId(String id) {
		return new Topic(id, description);
	}

	public Topic withDescription(String description) {
		return new Topic(id, description);
	}
}
