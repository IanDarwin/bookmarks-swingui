package bookmarks;

import bookmarks.data.JdbcDao;
import bookmarks.model.Bookmark;
import bookmarks.model.Topic;
import com.darwinsys.sql.Configuration;
import com.darwinsys.sql.DefaultConfigurationManager;

import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import java.sql.Connection;
import java.sql.SQLException;
import java.sql.Statement;
import java.util.List;

import static bookmarks.data.JdbcDao.makeQueryString;
import static org.junit.jupiter.api.Assertions.assertEquals;

public class JdbcDaoTest implements MockDataUser {

    static DefaultConfigurationManager mgr = new DefaultConfigurationManager();
    static Configuration config = null;
    static Connection conn;
    static JdbcDao dao;

    @BeforeAll
    public static void createDb() {
        String jdbcConnectionName = "test-hsqldb";
        JdbcDao.setJdbcConnectionName(jdbcConnectionName);
        dao = new JdbcDao();
        for (Configuration config : mgr.getConfigurations()) {
            if (config.getName().equals(jdbcConnectionName)) {
                JdbcDaoTest.config = config;
                break;
            }
        }
        if (config == null) {
            throw new IllegalArgumentException("No configuration found with id " + jdbcConnectionName);
        }

        conn = mgr.getConnection(config);
        if (conn == null) {
            throw new IllegalStateException("Mock Config " + config + "failed to yield Connection");
        }

        try {
            conn.prepareStatement("""
                    create table topic(
                    id          character varying(32) not null PRIMARY KEY,
                    description character varying(100)
                    )
                    """).execute();
            conn.prepareStatement("""
                    create table bookmark(
                    id       bigint  GENERATED ALWAYS AS IDENTITY primary key,
                    text     character varying(100)  not null,
                    url      character varying (255) not null,
                    topic_id character varying(32)not null REFERENCES topic(id)
                    )
                    """).execute();
        } catch (SQLException ex) {
            throw new RuntimeException("Database Error in Test: " + ex);
        }
    }

    @BeforeEach
    void resetDb() {
        try {
            conn = mgr.getConnection(config);
            Statement st = conn.createStatement();
            st.executeUpdate("delete from bookmark");
            st.executeUpdate("delete from topic");

            var ps = conn.prepareStatement("""
                insert into topic(id,description)values(?,?);
                """);
            ps.setString(1, aTopic.id());
            ps.setString(2, aTopic.description());
            ps.executeUpdate();

            ps = conn.prepareStatement("""
                insert into bookmark(text,url,topic_id)
                values(?, ?, ?)
                """);
				ps.setString(1, aBookmark.title());
				ps.setString(2, aBookmark.url());
				ps.setString(3, aBookmark.topic().id());
				ps.executeUpdate();
            dao.topics();   // refresh the list
        } catch (SQLException ex) {
            throw new RuntimeException("Database Error in Test: " + ex);
        }
    }

    @Test
    public void testQueryStringBuilder() {
        String test = "SELECT * from \\{tablename} where id = \\{foo.getId()}";
        JdbcDao.QueryInt ret = makeQueryString(test);
        assertEquals("SELECT * from  ? where id =  ?", ret.query());
        assertEquals(2, ret.args().size());
        assertEquals("tablename", ret.args().get(0));
        assertEquals("foo.getId()", ret.args().get(1));
    }

    @Test
    public void testAnotherQuery() {
        final String expect = """
            insert into bookmark(topic_id, text, url)
            values( ?,  ?,  ?)
            order by id""";
        var queryStr = """
            insert into bookmark(topic_id, text, url)
            values(\\{nb.topic().id()}, \\{nb.title()}, \\{nb.url()})
            order by id""";
        final String query = makeQueryString(queryStr).query();
        assertEquals(expect, query);
    }
    @Test
    public void testAddTopic() {
        Topic nt = new Topic("con", "Contents");
        dao.addTopic(nt);
        dao.topics();
        assertEquals(2, dao.topics().size());
        assertEquals(nt, dao.topics().getFirst());
    }

    @Test
    public void testAddBookmark() {
        Bookmark bm = new Bookmark(2, aTopic, "My other boring bookmark", "https://foo.bar");
        dao.addBookmark(bm);
        var list = dao.findBookmarksInTopic(aTopic.id());
        assertEquals(2, list.size());
        // Compare titles since generated IDs will differ
        assertEquals(bm.title(), list.getLast().title());
    }

    @Test
    public void testFindBookmarksByText() {
        List<Bookmark> results = dao.findBookmarksByText("umb");
        assertEquals(1, results.size());
        assertEquals("Mumble", results.getFirst().title());
        assertEquals(aTopic, results.getFirst().topic());
    }

    @Test
    public void testFindBookmarksByTextInTopic() {
        List<Bookmark> results = dao.findBookmarksByTextInTopic("Mumb", "NoTopic");
        assertEquals(1, results.size());
        assertEquals("Mumble", results.getFirst().title());
        assertEquals(aTopic, results.getFirst().topic());
    }

    @Test
    public void testFindBookmarksByTextNOTInTopic() {
        List<Bookmark> results = dao.findBookmarksByTextInTopic("Mumb", "jibberish");
        assertEquals(0, results.size());
    }

    @Test
    public void testFindTopicByText() {
        Topic t = dao.findTopicByText(aTopic.description());
        assertEquals(aTopic, t);
    }
}
