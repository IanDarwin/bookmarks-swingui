package bookmarks.data;

import bookmarks.model.Topic;

import java.util.*;

public interface TopicDao {
	/** Returns a *sorted* list of topics */
	List<Topic> topics();
	Topic addTopic(Topic nt);
	void updateTopic(Topic et);
	void removeTopic(Topic rmt);
	Topic findTopicByText(String text);
}
