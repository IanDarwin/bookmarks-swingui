package bookmarks.data;

import java.util.ArrayList;
import java.util.List;
import java.sql.*;

import bookmarks.model.Bookmark;
import bookmarks.model.Topic;
import com.darwinsys.sql.Configuration;
import com.darwinsys.sql.DefaultConfigurationManager;

/**
 * A JDBC DAO for the bookmarks database.
 * Here is the DBMS Schema, courtesy of psql(1):
 * <pre>
 *                          Table "public.topic"
 *    Column    |         Type          | Collation | Nullable | Default
 * -------------+-----------------------+-----------+----------+---------
 *  id          | character varying(32) |           | not null | PRIMARY KEY autoincrement
 *  description | character varying     |           |          |
 *
 *                          Table "public.bookmark"
 *   Column  |         Type          | Collation | Nullable |              Default
 * ----------+-----------------------+-----------+----------+-----------------------------------
 *  id       | bigint                |           | not null | primary key autoincrement
 *  text     | character varying     |           | not null |
 *  url      | character varying     |           | not null |
 *  topic_id | character varying(32) |           | not null |
 *  owner    | integer               |           |          | 1
 *  created  | date                  |           |          | now()
 *  viewed   | date                  |           |          |
 * Foreign-key constraints:
 *     "bookmark_topic_id_fkey" FOREIGN KEY (topic_id) REFERENCES topic(id)
 * </pre>
 */
public class JdbcDao implements Dao {

    private static DefaultConfigurationManager mgr;
    private static Connection conn;
    private static Configuration config;
    private static final String TABLE_TOPIC = "topic";
    private static final String TABLE_BOOKMARK = "bookmark";
    private final List<Topic> topics = new ArrayList<>();
    static String jdbcConnectionName = "bookmarks"; // Not final, replaced for testing.

    public JdbcDao() {
        // XXX Replace all with DefaultConfigurationManager.getConnection("bookmarks") after
        // the next release of darwinsys-api.
        mgr = new DefaultConfigurationManager();
        for (Configuration config : mgr.getConfigurations()) {
            if (config.getName().equals(jdbcConnectionName)) {
                this.config = config;
                return;
            }
        }
        throw new IllegalArgumentException("No configuration found with id " + "bookmarks");
    }

    public static String getJdbcConnectionName() {
        return jdbcConnectionName;
    }

    public static void setJdbcConnectionName(String jdbcConnectionName) {
        JdbcDao.jdbcConnectionName = jdbcConnectionName;
    }

    static Connection getConnection() {
        conn = mgr.getConnection(config);
        return conn;
    }

    // Statement builder/sanitizer, originally from https://openjdk.org/jeps/430
    public static PreparedStatement makePreparedStatement(String st)  {
            // 1. Replace StringTemplate placeholders with PreparedStatement placeholders

            final var queryInt = makeQueryString(st);
            try {
                // 2. Create the PreparedStatement on the connection
                PreparedStatement ps = conn.prepareStatement(queryInt.query);

                // 3. Set parameters of the PreparedStatement
                int index = 1;
                for (Object value : queryInt.args()) { // XXX
                    switch (value) {
                        case Integer i -> ps.setInt(index++, i);
                        case Float f -> ps.setFloat(index++, f);
                        case Double d -> ps.setDouble(index++, d);
                        case Boolean b -> ps.setBoolean(index++, b);
                        default -> ps.setString(index++, String.valueOf(value));
                    }
                }
                return ps;
            } catch (SQLException sex) {
                throw new RuntimeException("Database error: " + sex, sex);
            }
        }

    public record QueryInt(String query, List<String> args){}

    public static QueryInt makeQueryString(String st) {
        String[] fragments = st.split("\\{|}");
        StringBuilder sb = new StringBuilder();
        List<String> args = new ArrayList();
        for (int i = 0; i < fragments.length; i++) { // We need the index in the loop!
            String s = fragments[i];
            // System.out.println("s = " + s);
            if (s.endsWith("\\")) {
                sb.append(s.substring(0, s.length() - 1) + " ?");
                args.add(fragments[++i]);
            } else {
                sb.append(s);
            }
        }
        System.out.println("sb = '" + sb + "'");
        return new QueryInt(sb.toString(), args);
    }

    @Override
    public List<Topic> topics() {
        try (Connection conn = getConnection()){
            topics.clear();
            var stmt = conn.prepareStatement(
                    String.format("select id,description from %s order by description", TABLE_TOPIC));
            ResultSet rs = stmt.executeQuery();
            while (rs.next()) {
                topics.add(new Topic(rs.getString(1), rs.getString(2)));
            }
            return topics;
        } catch (SQLException sex) {
            throw new RuntimeException("Database error: " + sex, sex);
        }
    }

    @Override
    public Topic addTopic(Topic topic) {
        try (Connection conn = getConnection()){
            var query = """
                insert into topic(id, description)
                values(\\{nt.id()}, \\{nt.description()})
                """; //
            var ps = makePreparedStatement(query);
            ps.setString(1, topic.id());
            ps.setString(2, topic.description());
            ps.executeUpdate();
            topics();   // refresh in-memory list
            return topic;
        } catch (SQLException e) {
            throw new RuntimeException("Failed to create topic", e);
        }
    }

    @Override
    public void updateTopic(Topic et) {
        try (Connection conn = getConnection()){
            var query = """
                update topic set
                    id=\\{et.id()},
                    description=\\{et.description()}
                where id = \\{et.id()}
                """;
            var ps = makePreparedStatement(query);
            ps.setString(1, et.id());
            ps.setString(2, et.description());
            ps.executeUpdate();
        } catch (SQLException e) {
            throw new RuntimeException("Failed to update topic", e);
        }
        topics();   // refresh
    }

    @Override
    public void removeTopic(Topic topic) {
        try (Connection conn = getConnection()){
            var query = "delete from topic where id =  \\{rmt.id()};";
            var ps = makePreparedStatement(query);
            ps.setString(1, topic.id());
            ps.executeUpdate();
        } catch (SQLException e) {
            throw new RuntimeException("Failed to delete topic " + topic, e);
        }
        topics();   // refresh
    }

    @Override
    public Topic findTopicByText(String text) {
        for (Topic newTopic : topics) {
            if (newTopic.description().equals(text))
            return newTopic;
        }
        throw new RuntimeException("Failed to find topic like " + text);
    }

    @Override
    public List<Bookmark> findBookmarksInTopic(String topicName) {
        try (Connection conn = getConnection()){
            var list = new ArrayList<Bookmark>();
            var query = """
                select id, text, url from BOOKMARK
                where topic_id = \\{topicName}
                order by lower(text)""";
            ResultSet rs;
            try (var ps = makePreparedStatement(query)) {
                ps.setString(1, topicName);
                rs = ps.executeQuery();
                Topic topic = topicIdToTopic(topicName);
                while (rs.next()) {
                    list.add(new Bookmark(
                            rs.getInt(1),
                            topic,
                            rs.getString(2),
                            rs.getString(3)));
                }
            }
            return list;
        } catch (SQLException sex) {
            throw new RuntimeException("Database error: " + sex, sex);
        }
    }

    @Override
    public List<Bookmark> findBookmarksInTopic(Topic topic) {
        return findBookmarksInTopic(topic.description());
    }

    @Override
    public void addBookmark(Bookmark nb) {
        try (Connection conn = getConnection()){
            var query = """
                insert into bookmark(topic_id, text, url)
                values(\\{nb.topic().id()}, \\{nb.title()}, \\{nb.url()})
                """;
            System.out.println("QUERY==>" + makeQueryString(query).query);
            var ps = makePreparedStatement(query);
            ps.setString(1, nb.topic().id());
            ps.setString(2, nb.title());
            ps.setString(3, nb.url());
            ps.executeUpdate();
        } catch (SQLException e) {
            e.printStackTrace();
            throw new RuntimeException("Failed to create bookmark", e);
        }
    }

    @Override
    public void updateBookmark(Bookmark nb) {
        try (Connection conn = getConnection()){
            var query = """
                update bookmark set
                    topic_id=\\{nb.topic().id()},
                    text=\\{nb.title()},
                    url=\\{nb.url()}
                where id = \\{nb.id()}
                """;
            var ps = makePreparedStatement(query);
            ps.setString(1, nb.topic().id());
            ps.setString(2, nb.title());
            ps.setString(3, nb.url());
            ps.setInt(4, nb.id());
            ps.executeUpdate();
        } catch (SQLException e) {
            throw new RuntimeException("Failed to create bookmark", e);
        }
    }

    @Override
    public void removeBookmark(Bookmark rmb) {
        try (Connection conn = getConnection()) {
            int id = rmb.id();
            var query = "delete from bookmark where id = " + id + ";";
            var ps = conn.prepareStatement(query);
            ps.executeUpdate();
        } catch (SQLException e) {
            throw new RuntimeException("Failed to delete bookmark", e);
        }
    }

    @Override
    public List<Bookmark> findBookmarksByText(String toSearch) {
        try (Connection conn = getConnection()){
            var list = new ArrayList<Bookmark>();
            String queryString = String.format("""
                    select id, topic_id, text, url from %s
                    where lower(text) like lower('%%%s%%') order by text
                    """, TABLE_BOOKMARK, toSearch);
            var stmt = conn.prepareStatement(queryString);
            ResultSet rs = stmt.executeQuery();
            while (rs.next()) {
                list.add(new Bookmark(
                        rs.getInt(1),
                        topicIdToTopic(rs.getString(2)),
                        rs.getString(3),
                        rs.getString(4)));
            }
            return list;
        } catch (SQLException sex) {
            throw new RuntimeException("Database error: " + sex, sex);
        }
    }

    @Override
    public List<Bookmark> findBookmarksByTextInTopic(String toSearch, String topic_id) {
        try (Connection conn = getConnection()){
            var list = new ArrayList<Bookmark>();
            String queryString = String.format("""
                    select id, topic_id, text, url from %s
                    where lower(text) like lower('%%%s%%') AND topic_id = '%s' order by text
                    """, TABLE_BOOKMARK, toSearch, topic_id);
            var stmt = conn.prepareStatement(queryString);
            ResultSet rs = stmt.executeQuery();
            while (rs.next()) {
                list.add(new Bookmark(
                        rs.getInt(1),
                        topicIdToTopic(rs.getString(2)),
                        rs.getString(3),
                        rs.getString(4)));
            }
            return list;
        } catch (SQLException sex) {
            throw new RuntimeException("Database error: " + sex, sex);
        }
    }

    private Topic topicIdToTopic(String string) {
        for (Topic t : topics) {
            if (t.id().equals(string)) {
                return t;
            }
        }
        throw new RuntimeException("Topic '" + string + "' not found!");
    }
}
