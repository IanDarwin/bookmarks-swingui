package bookmarks;

import java.net.URL;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;

public class BookmarksUITest {

	@Test
	void testAutoFromUrl() throws Exception {
		URL input = new URL("https", "darwinsys.com", 443, "/nolongernews/2023/once-upon-a-midnight_dreary-12345");
		var expect = "Once upon a midnight dreary 12345";
		assertEquals(expect, BookmarksUI.autoFromUrl(input));
	}

	@Test
	void testAutoFromUrlNullInput() throws Exception {
		assertEquals("", BookmarksUI.autoFromUrl(new URL("https://foo.com")));
	}

	@Test
	void testAutoFromPageTitle() throws Exception {
		assertEquals("This Site is Deployed",
				BookmarksUI.autoFromPageTitle(new URL("https://darwinsys.com/deployed.html")));
	}

	@Test
	void testAutoFromPageTitleNull() throws Exception {
		assertEquals(BookmarksUI.MESSAGE_NO_TITLE,
				BookmarksUI.autoFromPageTitle(new URL("https://darwinsys.com/robots.txt")));

	}
}
	
