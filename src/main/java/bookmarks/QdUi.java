package bookmarks;

import javax.swing.*;
import java.awt.*;
import java.io.BufferedReader;
import java.io.IOException;
import java.io.InputStreamReader;
import java.util.ArrayList;
import java.util.List;
import java.util.Vector;

public class QdUi {

	static Desktop desktop = null;

	public static void main(String[] args) {

        if (Desktop.isDesktopSupported()) {
            desktop = Desktop.getDesktop();
        } else {
            JOptionPane.showMessageDialog(null, "no desktop support");
            return;
        }

		new QdUi().setVisible(true);
	}

	record Topic(String shortName, String description) {
		@Override
		public String toString() {
			return description;
		}
	}

	record Bookmark(String title, String url) {
		@Override
		public String toString() {
			return title;
		}
	}

	static final int WIDTH = 800, SCROLL_WIDTH = 30, GUTTER = 15 + SCROLL_WIDTH, HEIGHT = 600;

	private final JFrame jf = new JFrame("Bookmarks");
	private QdUi() {
		jf.setLayout(new BorderLayout());
		jf.setDefaultCloseOperation(JFrame.EXIT_ON_CLOSE);

		Dao dao = new QDDao();

		List<Topic> topicList = new Vector();
		List<Bookmark> bookmarksList = new Vector();

		JList<Topic> topics = new JList((Vector)topicList);
		JList<Bookmark> bookmarks = new JList((Vector)bookmarksList);

		topics.setBackground(Color.PINK);
		topics.setPreferredSize(new Dimension(200, HEIGHT));
		jf.add(BorderLayout.WEST, new JScrollPane(topics));
		topicList.addAll(dao.topics());
		
		topics.addListSelectionListener(e-> {
			if (e.getValueIsAdjusting())
				// Avoid doing the update twice
				return;
			bookmarksList.clear();
			bookmarksList.addAll(dao.bookmarks(topics.getSelectedValue().shortName));
			bookmarks.updateUI();
		});

		JPopupMenu topicsPopup = new JPopupMenu("Topics") {
			@Override
			public void show(Component invoker, int x, int y) {
				int row = topics.locationToIndex(new Point(x, y));
				if (row != -1) {
					topics.setSelectedIndex(row);
				}
				super.show(invoker, x, y);
			}
		};
		topicsPopup.add(new JMenuItem("Add"));
		topicsPopup.add(new JMenuItem("Edit"));
		topicsPopup.add(new JMenuItem("Remove"));
		topics.setComponentPopupMenu(topicsPopup);

		bookmarksList.add(new Bookmark(
				"Select a topic to view bookmarked articles.", null));
		bookmarks.setBackground(Color.CYAN);
		bookmarks.setPreferredSize(new Dimension(600, HEIGHT));
		jf.add(BorderLayout.EAST, new JScrollPane(bookmarks));
		bookmarks.addListSelectionListener(evt-> {
			if (evt.getValueIsAdjusting())
				// Avoid doing the update twice
				return;
			var urlStr = bookmarks.getSelectedValue().url;
			if (desktop.isSupported(Desktop.Action.BROWSE)) {
				try {
					desktop.browse(new java.net.URI(urlStr));
				} catch (Exception ex) {
					JOptionPane.showMessageDialog(jf, "Desktop.browse() failed: " + ex);
				}
			} else {
				JOptionPane.showMessageDialog(jf, "Desktop doesn't support browse(); can't view " + urlStr);
			}
		});

		JPopupMenu bookmarksPopup = new JPopupMenu("bookmarks") {
			@Override
			public void show(Component invoker, int x, int y) {
				int row = bookmarks.locationToIndex(new Point(x, y));
				if (row != -1) {
					bookmarks.setSelectedIndex(row);
				}
				super.show(invoker, x, y);
			}
		};
		bookmarksPopup.add(new JMenuItem("Add"));
		bookmarksPopup.add(new JMenuItem("Edit"));
		bookmarksPopup.add(new JMenuItem("Remove"));
		bookmarks.setComponentPopupMenu(bookmarksPopup);

		jf.setSize(WIDTH + GUTTER, HEIGHT);
	}
	private void setVisible(boolean vis) {
		jf.setVisible(vis);
	}

	interface Dao {
		List<Topic> topics();
		void addTopic(Topic nt);
		void updateTopic(Topic et);
		List<Bookmark> bookmarks(String topic);
		void addBookmark(Bookmark nb);
		void updateBookmark(Bookmark eb);
	}

	private class QDDao implements Dao {
		public List<Topic> topics() {
			List<Topic> ret = new ArrayList<>();
			try {
				final Process p = Runtime.getRuntime().exec("bookmark -t");
				var is = new BufferedReader(new InputStreamReader(p.getInputStream()));
				String line;
				while ((line = is.readLine()) != null) {
					String[] split = line.split("\\|");
					if (split.length != 3 || split[2].trim().equals("description")) {
						continue;	 // skip headers, footers
					}
					ret.add(new Topic(split[1].trim(), split[2].trim()));
				}
			} catch (IOException e) {
				throw new RuntimeException("IO Error", e);
			}
			return ret;
		}

		public List<Bookmark> bookmarks(String topic) {
			List<Bookmark> ret = new ArrayList<>();
			try {
				final Process p = Runtime.getRuntime().exec("bookmark " + topic);
				var is = new BufferedReader(new InputStreamReader(p.getInputStream()));
				String line;
				while ((line = is.readLine()) != null) {
					String[] split = line.split("\\|");
					if (split.length != 2 || split[0].trim().equals("text")) {
						continue;	 // skip headers, footers
					}
					ret.add(new Bookmark(split[0].trim(), split[1].trim()));
				}
			} catch (IOException e) {
				throw new RuntimeException("IO Error", e);
			}
			return ret;
		}

		public void addTopic(Topic nt) {
			throw new UnsupportedOperationException();
		}
		public void updateTopic(Topic et) {
			throw new UnsupportedOperationException();
		}
		public void addBookmark(Bookmark nb) {
			throw new UnsupportedOperationException();
		}
		public void updateBookmark(Bookmark eb) {
			throw new UnsupportedOperationException();
		}
	}
}
