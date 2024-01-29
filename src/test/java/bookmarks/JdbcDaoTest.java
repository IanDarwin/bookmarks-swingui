package bookmarks;

import com.darwinsys.sql.Configuration;
import com.darwinsys.sql.DefaultConfigurationManager;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.SQLException;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;

public class JdbcDaoTest implements FakeBookmarkUser {

    static DefaultConfigurationManager mgr = new DefaultConfigurationManager();
    static Configuration config = null;
    static Connection conn;
    static StringTemplate.Processor<PreparedStatement, RuntimeException> SQL;
    static JdbcDao dao;


    @BeforeAll
    public static void createDb() {
        System.out.println("In createDb()");
        JdbcDao.jdbcConnectionName = "test-hsqldb";
        dao = new JdbcDao();
        var mgr = new DefaultConfigurationManager();
        for (Configuration config : mgr.getConfigurations()) {
            if (config.getName().equals(JdbcDao.jdbcConnectionName)) {
                JdbcDaoTest.config = config;
                break;
            }
        }
        if (config == null) {
            throw new IllegalArgumentException("No configuration found with name " + "bookmarks");
        }

        System.out.println(STR."config = \{config}");
        conn = mgr.getConnection(config);
        SQL = new JdbcDao.QueryBuilder(conn);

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
            System.out.println("BeforeAll: creates and insert done");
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
        var conn = mgr.getConnection(config);
        List<Bookmark> results = dao.findText("umb");
        System.out.println(STR."results = \{results}");
        assertEquals(1, results.size());
        assertEquals("Mumble", results.getFirst().title());
        assertEquals(aTopic, results.getFirst().topic());
    }
}
