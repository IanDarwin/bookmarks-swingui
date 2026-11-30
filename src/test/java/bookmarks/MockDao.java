package bookmarks;

import bookmarks.data.Dao;
import bookmarks.model.Bookmark;
import bookmarks.model.Topic;

import java.util.*;

/**
 * A Trivial in-memory DAO implementation.
 */
public class MockDao implements Dao {

    // Model
    final List<Topic> topicList = new ArrayList<>();
    final List<Bookmark> bookmarksList = new ArrayList<>();

    @Override
    public List<Topic> topics() {
        return topicList;
    }

    @Override
    public Topic addTopic(Topic topic) {
        topicList.add(topic);
        return topic;
    }

    @Override
    public void updateTopic(Topic et) {
        throw new UnsupportedOperationException("updateTopic");
    }

    @Override
    public void removeTopic(Topic rmt) {
        topicList.remove(rmt);
    }

    @Override
    public Topic findTopicByText(String text) {
        for (Topic topic : topicList) {
            if (topic.description().contains(text)) {
                return topic;
            }
        }
        throw new IllegalArgumentException("Found no topic with text " + text);
    }

    @Override
    public List<Bookmark> findBookmarksInTopic(String topic) {
        List<Bookmark> ret = new ArrayList<>();
        for (Bookmark b : bookmarksList) {
            if (b.topic().id().equals(topic))
                ret.add(b);
        }
        return ret;
    }
    public List<Bookmark> findBookmarksInTopic(Topic topic) {
        return findBookmarksInTopic(topic.description());
    }


	@Override
	public List<Bookmark> findBookmarksByText(String searchText) {
		return List.of(new Bookmark(0, null, "Mock Bookmark!", "https://no.such.website.com/"));
	}

    @Override
    public List<Bookmark> findBookmarksByTextInTopic(String text, String topic_id) {
        Topic topic = new Topic("ttop", "Utopian Testian Topic");
        return List.of(new Bookmark(0, topic, "Mock Bookmark!", "https://no.such.website.com/"));
    }

    @Override
    public void addBookmark(Bookmark nb) {
        bookmarksList.add(nb);
    }

    @Override
    public void updateBookmark(Bookmark eb) {

    }

    @Override
    public void removeBookmark(Bookmark rmb) {
        bookmarksList.remove(rmb);
    }

    public List<Topic> getTopicList() {
        return topicList;
    }

    public List<Bookmark> getBookmarksList() {
        return bookmarksList;
    }
}
