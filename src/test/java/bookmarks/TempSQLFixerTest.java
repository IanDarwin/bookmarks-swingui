package bookmarks;

import bookmarks.data.JdbcDao;
import org.junit.jupiter.api.Test;

import static bookmarks.data.JdbcDao.makeQueryString;
import static org.junit.jupiter.api.Assertions.assertEquals;

public class TempSQLFixerTest {

    @Test
    public void testQueryStringBuilder() {
        String test = "SELECT * from \\{tablename} where id = \\{foo.getId()}";
        JdbcDao.QueryInt ret = makeQueryString(test);
        assertEquals("SELECT * from ? where id = ?", ret.query());
        assertEquals(2, ret.args().size());
        assertEquals("tablename", ret.args().get(0));
        assertEquals("foo.getId()", ret.args().get(1));
    }

    @Test
    public void testAnotherQuery() {
        final String expect = """
            insert into bookmark(topic_id, text, url)
            values ?, ?, ?""";
        var queryStr = """
            insert into bookmark(topic_id, text, url)
            values(\\{nb.topic().name()}, \\{nb.title()}, \\{nb.url()})
            """;
        final String query = makeQueryString(queryStr).query();
        assertEquals(expect, query);
    }
}
