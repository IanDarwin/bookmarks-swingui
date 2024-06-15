package bookmarks.data;

import java.util.ArrayList;
import java.util.List;
import java.sql.*;
import java.lang.StringTemplate;

import bookmarks.data.Dao;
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
    static StringTemplate.Processor<PreparedStatement, RuntimeException> SQL;
    private static final String TABLE_TOPIC = "topic";
    private static final String TABLE_BOOKMARK = "bookmark";
    private final List<Topic> topics = new ArrayList<>();
    static String jdbcConnectionName = "bookmarks"; // Not final, for testing.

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
        throw new IllegalArgumentException("No configuration found with name " + "bookmarks");
    }

    public static String getJdbcConnectionName() {
        return jdbcConnectionName;
    }

    public static void setJdbcConnectionName(String jdbcConnectionName) {
        JdbcDao.jdbcConnectionName = jdbcConnectionName;
    }

    static Connection getConnection() {
        conn = mgr.getConnection(config);
        SQL = new QueryBuilder(conn);
        return conn;
    }

    // Statement builder/sanitizer, originally from https://openjdk.org/jeps/430
    record QueryBuilder(Connection conn)
            implements StringTemplate.Processor<PreparedStatement, RuntimeException> {

        public PreparedStatement process(StringTemplate st)  {
            // 1. Replace StringTemplate placeholders with PreparedStatement placeholders
            String query = String.join("?", st.fragments());

            try {
                // 2. Create the PreparedStatement on the connection
                PreparedStatement ps = conn.prepareStatement(query);

                // 3. Set parameters of the PreparedStatement
                int index = 1;
                for (Object value : st.values()) {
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
                throw new RuntimeException(STR."Database error: \{sex}", sex);
            }
        }
    }

    public static StringTemplate.Processor<PreparedStatement, RuntimeException> getSQL() {
        if (SQL == null) {
            SQL = new QueryBuilder(getConnection());
        }
        return SQL;
    }

    @Override
    public List<Topic> topics() {
        try (Connection conn = getConnection()){
            topics.clear();
            var stmt = conn.prepareStatement(
                    STR."select id,description from \{TABLE_TOPIC} order by description");
            ResultSet rs = stmt.executeQuery();
            while (rs.next()) {
                topics.add(new Topic(rs.getString(1), rs.getString(2)));
            }
            return topics;
        } catch (SQLException sex) {
            throw new RuntimeException(STR."Database error: \{sex}", sex);
        }
    }

    @Override
    public void addTopic(Topic nt) {
        try (Connection conn = getConnection()){
            SQL."""
                insert into topic(id, description)
                values(\{nt.name()}, \{nt.description()})
                """.executeUpdate();
        } catch (SQLException e) {
            throw new RuntimeException("Failed to create topic", e);
        }
        topics();   // refresh
    }

    @Override
    public void updateTopic(Topic et) {
        try (Connection conn = getConnection()){
            SQL."""
                update topic set
                    id=\{et.name()},
                    description=\{et.description()}
                where id = \{et.name()}
                """.executeUpdate();
        } catch (SQLException e) {
            throw new RuntimeException("Failed to update topic", e);
        }
        topics();   // refresh
    }

    @Override
    public void removeTopic(Topic rmt) {
        try (Connection conn = getConnection()){
            SQL."delete from topic where id =  \{rmt.name()};".executeUpdate();
        } catch (SQLException e) {
            throw new RuntimeException(STR."Failed to delete topic \{rmt}", e);
        }
        topics();   // refresh
    }

    @Override
    public List<Bookmark> bookmarks(String topicName) {
        try (Connection conn = getConnection()){
            var list = new ArrayList<Bookmark>();
            var rs = SQL."""
                select id, text, url from BOOKMARK
                where topic_id = \{topicName}
                order by lower(text)""".executeQuery();
            Topic topic = topicNameToTopic(topicName);
            while (rs.next()) {
                list.add(new Bookmark(
                        rs.getInt(1),
                        topic,
                        rs.getString(2),
                        rs.getString(3)));
            }
            return list;
        } catch (SQLException sex) {
            throw new RuntimeException(STR."Database error: \{sex}", sex);
        }
    }

    @Override
    public void addBookmark(Bookmark nb) {
        try (Connection conn = getConnection()){
            SQL."""
                insert into bookmark(topic_id, text, url)
                values(\{nb.topic().name()}, \{nb.title()}, \{nb.url()})
                """.executeUpdate();
        } catch (SQLException e) {
            throw new RuntimeException("Failed to create bookmark", e);
        }
    }

    @Override
    public void updateBookmark(Bookmark nb) {
        try (Connection conn = getConnection()){
            SQL."""
                update bookmark set
                    topic_id=\{nb.topic().name()},
                    text=\{nb.title()},
                    url=\{nb.url()}
                where id = \{nb.id()}
                """.executeUpdate();
        } catch (SQLException e) {
            throw new RuntimeException("Failed to create bookmark", e);
        }
    }

    @Override
    public void removeBookmark(Bookmark rmb) {
        try (Connection conn = getConnection()){
            SQL."delete from bookmark where id =  \{rmb.id()};".executeUpdate();
        } catch (SQLException e) {
            throw new RuntimeException("Failed to delete bookmark", e);
        }
    }

    @Override
    public List<Bookmark> findText(String toSearch) {
        try (Connection conn = getConnection()){
            var list = new ArrayList<Bookmark>();
            String queryString = STR."""
                    select id, topic_id, text, url from \{TABLE_BOOKMARK}
                    where lower(text) like lower('%\{toSearch}%') order by text
                    """;
            var stmt = conn.prepareStatement(queryString);
            ResultSet rs = stmt.executeQuery();
            while (rs.next()) {
                list.add(new Bookmark(
                        rs.getInt(1),
                        topicNameToTopic(rs.getString(2)),
                        rs.getString(3),
                        rs.getString(4)));
            }
            return list;
        } catch (SQLException sex) {
            throw new RuntimeException(STR."Database error: \{sex}", sex);
        }
    }

    private Topic topicNameToTopic(String string) {
        for (Topic t : topics) {
            if (t.name().equals(string)) {
                return t;
            }
        }
        throw new RuntimeException(STR."Topic \{string} not found!");
    }
}
