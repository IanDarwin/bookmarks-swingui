package bookmarks;

public record Topic(int id, String name, String description) {
	@Override
	public String toString() {
		return description;
	}
}
