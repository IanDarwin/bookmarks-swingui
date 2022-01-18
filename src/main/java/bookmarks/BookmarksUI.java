package bookmarks;

import javax.swing.*;
import java.awt.*;
import java.awt.datatransfer.*;
import java.io.*;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import java.util.Vector;

public class BookmarksUI {

	static Desktop desktop = null;

	public static void main(String[] args) {

        if (Desktop.isDesktopSupported()) {
            desktop = Desktop.getDesktop();
        } else {
            JOptionPane.showMessageDialog(null, "no desktop support");
            return;
        }

		new BookmarksUI().setVisible(true);
	}

	record Topic(int id, String name, String description) {
		@Override
		public String toString() {
			return description;
		}
	}

	record Bookmark(int id, Topic topic, String title, String url) {
		@Override
		public String toString() {
			return title;
		}
		/** Reconstruct a Bookmark, preserving its ID property */
		public Bookmark with(Topic topic, String title, String url) {
			return new Bookmark(id, topic, title, url);
		}
	}

	static final int WIDTH = 800, SCROLL_WIDTH = 30, GUTTER = 15 + SCROLL_WIDTH, HEIGHT = 600;

	private final JFrame jf = new JFrame("Bookmarks");

	// Model
	List<Topic> topicList = new Vector<>();
	List<Bookmark> bookmarksList = new Vector<>();

	private BookmarksUI() {
		jf.setLayout(new BorderLayout());
		jf.setDefaultCloseOperation(JFrame.EXIT_ON_CLOSE);

		Dao dao = new ShellScriptDao();

		// View
		JList<Topic> topics = new JList<>((Vector<Topic>)topicList);
		JList<Bookmark> bookmarks = new JList<>((Vector<Bookmark>)bookmarksList);

		// Controllers
		JMenuBar bar = new JMenuBar();
		jf.setJMenuBar(bar);

		JMenu fileMenu = new JMenu("File");
		bar.add(fileMenu);
		JMenuItem miImport = new JMenuItem("Import...");
		miImport.setEnabled(false);
		fileMenu.add(miImport);
		JMenuItem miExport = new JMenuItem("Export HTML...");
		miExport.addActionListener(e -> {
			try {
				var chooser = new JFileChooser();
				chooser.setFileSelectionMode(JFileChooser.FILES_ONLY);
				int returnVal = chooser.showOpenDialog(jf);
				if (returnVal == JFileChooser.APPROVE_OPTION) {
					File file = chooser.getSelectedFile();
					System.out.println("You chose a " +
							(file.isFile() ? "file" : "directory") +
							" named: " + file.getPath());
					new HtmlExporter().exportAll(dao, new FileWriter(file));
				} else {
					System.out.println("You did not choose a filesystem object.");
				}
			} catch (IOException ex) {
				JOptionPane.showMessageDialog(jf, "Export failed: " + e,
						"Export failed", JOptionPane.ERROR_MESSAGE);
			}
		});
		fileMenu.add(miExport);
		fileMenu.addSeparator();
		JMenuItem miExitApp = new JMenuItem("Exit");
		fileMenu.add(miExitApp);
		miExitApp.addActionListener(e -> System.exit(0));

		JMenu editMenu = new JMenu("Edit");
		bar.add(editMenu);
		JMenuItem miFindBookmark = new JMenuItem("Find Bookmark...");
		miFindBookmark.setEnabled(false);
		editMenu.add(miFindBookmark);
		JMenuItem miAddTopic = new JMenuItem("Add Topic...");
		miAddTopic.setEnabled(false);
		editMenu.add(miAddTopic);
		JMenuItem miAddBookmark = new JMenuItem("Add Bookmark...");
		editMenu.add(miAddBookmark);
		miAddBookmark.addActionListener(e ->  {

			BookmarkEditPanel myPanel = new BookmarkEditPanel(topicList);

			int result = JOptionPane.showConfirmDialog(jf,
				myPanel, "Add Bookmark", JOptionPane.OK_CANCEL_OPTION);
			if (result != JOptionPane.OK_OPTION) {
				return;
			}
			Topic topic = ((Topic)myPanel.jComboBox.getSelectedItem());
			Bookmark bm = new Bookmark(0, topic, myPanel.textTF.getText(), myPanel.urlTF.getText());
			dao.addBookmark(bm);
			// XXX copied from below, should become a function
			bookmarksList.clear();
            bookmarksList.addAll(dao.bookmarks(topic.name()));
			// Select the given topic
			for (int i = 0; i < topicList.size(); i++) {
				Topic t = topicList.get(i);
				if (t.name().equals(topic.name)) {
					topics.setSelectedIndex(i);
					break;
				}
			}
            bookmarks.updateUI();
		});
		editMenu.addSeparator();
		JMenuItem miPrefs = new JMenuItem("Preferences...");
		miPrefs.setEnabled(false);
		editMenu.add(miPrefs);

		JMenu helpMenu = new JMenu("Help");
		bar.add(helpMenu);
		JMenuItem miAbout = new JMenuItem("About...");
		helpMenu.add(miAbout);
		miAbout.addActionListener(e -> JOptionPane.showMessageDialog(jf,
			"""
			Bookmarks Application v0.0.1.
			Several menu actions not implemented yet!
		"""));


		topics.setBackground(Color.PINK);
		topics.setPreferredSize(new Dimension(200, HEIGHT));
		jf.add(BorderLayout.WEST, new JScrollPane(topics));
		topicList.addAll(dao.topics());
		
		topics.addListSelectionListener(e-> {
			if (e.getValueIsAdjusting())
				// Avoid doing the update twice
				return;
			bookmarksList.clear();
			bookmarksList.addAll(dao.bookmarks(topics.getSelectedValue().name));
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
		JMenuItem editTopic = new JMenuItem("Edit...");
		editTopic.addActionListener(e->System.out.println("Edit Topic"));
		topicsPopup.add(editTopic);
		JMenuItem removeTopic = new JMenuItem("Remove");
		removeTopic.addActionListener(e->System.out.println("Remove Topic"));
		topicsPopup.add(removeTopic);
		topics.setComponentPopupMenu(topicsPopup);

		bookmarksList.add(new Bookmark(0, null,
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

		JTextField status = new JTextField("URL Here");
		jf.add(BorderLayout.SOUTH, status);

		JPopupMenu bookmarksPopup = new JPopupMenu("Bookmarks") {
			@Override
			public void show(Component invoker, int x, int y) {
				int row = bookmarks.locationToIndex(new Point(x, y));
				if (row != -1) {
					bookmarks.setSelectedIndex(row);
				}
				super.show(invoker, x, y);
			}
		};
		JMenuItem editBookmark = new JMenuItem("Edit...");
		editBookmark.addActionListener(e->{
			var myPanel = new BookmarkEditPanel(topicList);
			int ix = bookmarks.getSelectedIndex();
			var bookmark = bookmarksList.get(ix);
			myPanel.jComboBox.setSelectedItem(bookmark.topic());
			myPanel.textTF.setText(bookmark.title());
			myPanel.urlTF.setText(bookmark.url());

			int result = JOptionPane.showConfirmDialog(jf,
				myPanel, "Edit Bookmark", JOptionPane.OK_CANCEL_OPTION);
			if (result != JOptionPane.OK_OPTION) {
				return;
			}
			Topic topic = ((Topic)myPanel.jComboBox.getSelectedItem());
			Bookmark bm = bookmark.with(topic, myPanel.textTF.getText(), myPanel.urlTF.getText());
			dao.updateBookmark(bm);
		});
		bookmarksPopup.add(editBookmark);

		JMenuItem removeBookmark = new JMenuItem("Remove");
		removeBookmark.addActionListener(e->{
			int ix = bookmarks.getSelectedIndex();
			var bookmark = bookmarksList.get(ix);
			dao.removeBookmark(bookmark);
			bookmarksList.clear();
            bookmarksList.addAll(dao.bookmarks(bookmark.topic.name()));
			bookmarks.updateUI();
		});
		bookmarksPopup.add(removeBookmark);
		JMenuItem miCopyLinkURL = new JMenuItem("Copy Link URL");
		miCopyLinkURL.addActionListener(e -> {
			int ix = bookmarks.getSelectedIndex();
			var bookmark = bookmarksList.get(ix);
			var selection = new StringSelection(bookmark.url());
			Toolkit.getDefaultToolkit().getSystemClipboard().setContents(selection, selection);
		});
		bookmarksPopup.add(miCopyLinkURL);
		JMenuItem miCopyLinkText = new JMenuItem("Copy Link Text");
		miCopyLinkText.addActionListener(e -> {
			int ix = bookmarks.getSelectedIndex();
			var bookmark = bookmarksList.get(ix);
			var selection = new StringSelection(bookmark.title());
			Toolkit.getDefaultToolkit().getSystemClipboard().setContents(selection, selection);
		});
		bookmarksPopup.add(miCopyLinkText);
		bookmarks.setComponentPopupMenu(bookmarksPopup);

		jf.setSize(WIDTH + GUTTER, HEIGHT);
		jf.setLocation(50, 50);
	}

	private class BookmarkEditPanel extends JPanel {
		
		JComboBox<Topic> jComboBox;
		JTextField urlTF;
		JTextField textTF;
		BookmarkEditPanel(List<Topic> topicList) {
			jComboBox = new JComboBox<>((Vector<Topic>)topicList);
			add(jComboBox);
			add(Box.createHorizontalStrut(15)); // spacer
			add(new JLabel("URL:"));
			urlTF = new JTextField(20);
			add(urlTF);
			add(Box.createHorizontalStrut(15)); // spacer
			add(new JLabel("Text:"));
			textTF = new JTextField(20);
			add(textTF);
		}
	}

	private void setVisible(boolean vis) {
		jf.setVisible(vis);
	}

	Topic topicNameToTopic(String topicName) {
		for (Topic t : topicList)
			if (t.name().equals(topicName))
				return t;
		throw new IllegalStateException("topicNameToTopic: no match for " + topicName);
	}

	interface Dao {
		List<Topic> topics();
		void addTopic(Topic nt);
		void updateTopic(Topic et);
		void removeTopic(Topic rmt);
		List<Bookmark> bookmarks(String topic);
		void addBookmark(Bookmark nb);
		void updateBookmark(Bookmark eb);
		void removeBookmark(Bookmark rmb);
	}

	/**
	 * Initial kludgy fragile DAO that mostly just runs existing shell scripts to get data.
	 */
	private class ShellScriptDao implements Dao {
		public List<Topic> topics() {
			List<Topic> ret = new ArrayList<>();
			try {
				final Process p = Runtime.getRuntime().exec("bookmark -t");
				var is = new BufferedReader(new InputStreamReader(p.getInputStream()));
				is.readLine();	// header
				is.readLine();	// line of ---+
				String line;
				while ((line = is.readLine()) != null) {
					String[] split = line.split("\\|");
					if (split.length != 3) {
						continue;	 // skip headers, footers
					}
					ret.add(new Topic(Integer.parseInt(split[0].trim()), split[1].trim(), split[2].trim()));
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
		public void removeTopic(Topic rmt) {
			throw new UnsupportedOperationException();
		}

		public List<Bookmark> bookmarks(String topicName) {
			var topic = topicNameToTopic(topicName);
			List<Bookmark> ret = new ArrayList<>();
			try {
				final Process p = Runtime.getRuntime().exec("bookmark " + topicName);
				var is = new BufferedReader(new InputStreamReader(p.getInputStream()));
				is.readLine();	// header
				is.readLine();	// line of ---+
				String line;
				while ((line = is.readLine()) != null) {
					String[] split = line.split("\\|");
					if (split.length != 3) {
						continue;	 // skip headers, footers
					}
					ret.add(new Bookmark(Integer.parseInt(split[0].trim()),
						topic, split[1].trim(), split[2].trim()));
				}
				is.close();
			} catch (IOException e) {
				throw new RuntimeException("IO Error", e);
			}
			return ret;
		}

		public void addBookmark(Bookmark nb) {
			if (!sanitary(nb.title()) || !sanitary(nb.url()))
				throw new IllegalArgumentException("Unsanitary database input");
			try {
				final Process p = new ProcessBuilder("bookmark", nb.topic.name, nb.url, nb.title).start();
				p.waitFor();
			} catch (Exception e) {
				throw new RuntimeException("Add bookmark Error", e);
			}
		}

		private boolean sanitary(String s) {
			return
				s.indexOf(";") < 0 &&
				s.indexOf("'") < 0;
		}

		public void updateBookmark(Bookmark revised) {
			if (!sanitary(revised.title()) || !sanitary(revised.url()))
				throw new IllegalArgumentException("Unsanitary database input");
			try {
				final Process p = new ProcessBuilder("bookmark", "-u", 
					revised.topic.name, revised.url(), revised.title(), Integer.toString(revised.id()))
					.start();
				p.waitFor();
				var ret = p.exitValue();
				if (ret != 0) {
					throw new RuntimeException("update command exit status " + p.exitValue());
				}
			} catch (InterruptedException | IOException e) {
				throw new RuntimeException("Update Error", e);
			}
		}

		/** This method impl is q&d since bookmark script doesn't handle yet */
		public void removeBookmark(Bookmark eb) {
			var psqlCmd = String.format("psql -d bookmarks -c 'delete from bookmark where id = %d;'", eb.id());
			try {
				final Process p = new ProcessBuilder("ssh", "dbhost", psqlCmd).start();
				p.waitFor();
				var ret = p.exitValue();
				if (ret != 0) {
					throw new RuntimeException("update command exit status " + p.exitValue());
				}
			} catch (Exception e) {
				throw new RuntimeException("Remove failed", e);
			}
		}
	}

	interface Exporter {
		void exportAll(Dao dao, Writer out);
	}
	class HtmlExporter implements Exporter {

		@Override
		public void exportAll(Dao dao, Writer out) {
			var pout = new PrintWriter(out);
			var topics = dao.topics();
			pout.println("""
					<!DOCTYPE NETSCAPE-Bookmark-file-1>
					<html>
					<head>
						<meta http-equiv="Content-Type" content="text/html; charset=UTF-8">
						<title>Bookmarks</title>
					</head>
					<body>
					""");
			for (Topic t : topics) {
				System.out.println(t.description());
				pout.printf("<h1>%s</ht>\n", t.description());
				var bml = dao.bookmarks(t.name());
				for (Bookmark bm : bml) {
					pout.printf("<dt><a href='%s'>%s</a></dt>\n", bm.url, bm.title);
				}
			}
		}
	}
}
