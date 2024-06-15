package bookmarks;

import bookmarks.data.JdbcDao;
import bookmarks.model.Bookmark;
import bookmarks.model.Topic;
import com.darwinsys.sql.Configuration;
import com.darwinsys.sql.DefaultConfigurationManager;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.SQLException;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;

public class JdbcDaoTest implements MockDataUser {

    static DefaultConfigurationManager mgr = new DefaultConfigurationManager();
    static Configuration config = null;
    static Connection conn;
    static StringTemplate.Processor<PreparedStatement, RuntimeException> SQL;
    static JdbcDao dao;


    @BeforeAll
    public static void createDb() {
        String jdbcConnectionName = "test-hsqldb";
        JdbcDao.setJdbcConnectionName(jdbcConnectionName);
        dao = new JdbcDao();
        var mgr = new DefaultConfigurationManager();
        for (Configuration config : mgr.getConfigurations()) {
            if (config.getName().equals(jdbcConnectionName)) {
                JdbcDaoTest.config = config;
                break;
            }
        }
        if (config == null) {
            throw new IllegalArgumentException("No configuration found with name " + jdbcConnectionName);
        }

        conn = mgr.getConnection(config);
        if (conn == null) {
            throw new IllegalStateException(STR."Mock Config \{config} failed to yield Connection");
        }
        SQL = JdbcDao.getSQL();
        if (SQL == null) {
            throw new IllegalStateException("Config found but SQL is null");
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
            SQL."""
                insert into topic(id,description)values(\{aTopic.name()},\{aTopic.description()}
                )
                """.executeUpdate();
            SQL."""
                insert into bookmark(text,url,topic_id)
                values(\{aBookmark.title()}, \{aBookmark.url()}, \{aBookmark.topic().name()}
                )
                """.executeUpdate();
            dao.topics();   // refresh the list
        } catch (SQLException ex) {
            throw new RuntimeException(STR."Database Error in Test: \{ex}");
        }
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
        Bookmark bm = new Bookmark(2, aTopic, "Another boring bookmark", "https://foo.bar");
        dao.addBookmark(bm);
        var list = dao.bookmarks(aTopic.name());
        assertEquals(2, list.size());
        // Compare titles since generated IDs will differ
        assertEquals(bm.title(), list.getFirst().title());
    }

    @Test
    public void testFindText() {
        List<Bookmark> results = dao.findText("umb");
        assertEquals(1, results.size());
        assertEquals("Mumble", results.getFirst().title());
        assertEquals(aTopic, results.getFirst().topic());
    }
}
