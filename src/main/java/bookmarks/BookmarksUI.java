package bookmarks;

import bookmarks.data.Dao;
import bookmarks.data.JdbcDao;
import bookmarks.io.HtmlExporter;
import bookmarks.io.HtmlImporter;
import bookmarks.model.Bookmark;
import bookmarks.model.Topic;
import com.darwinsys.swingui.ClearableTextField;
import com.darwinsys.swingui.layout.ColumnLayout;

import javax.swing.*;
import javax.swing.Timer;
import java.awt.*;
import java.awt.datatransfer.DataFlavor;
import java.awt.datatransfer.StringSelection;
import java.awt.event.*;
import java.io.*;
import java.net.*;
import java.net.URL;
import java.util.*;
import java.util.List;

import static java.lang.Thread.currentThread;

/**
 * The main program for the Swing UI for Bookmarks.
 */
public class BookmarksUI {

	public static final String EMPTY_BOOKMARKS_LIST_MESSAGE = "Select a topic to view bookmarked articles. Use Help menu for help.";
	public static final String MESSAGE_NO_TITLE = "NoTitleFound";
	public static final String FALLBACK_BROWSER = "firefox";

	static Desktop desktop;

	static final int WIDTH = 800, HEIGHT = 600;    // pack() makes it too small
	static Properties appProperties;
	private final JDialog progressDialog;
	String lastSearchString;

	// Model
	final List<Topic> topicList = new Vector<>();
	Dao dao = new JdbcDao();
	final List<Bookmark> bookmarksList = new Vector<>();

	// View
	private final JFrame jf = new JFrame("Bookmarks");
	private final JTextField status = new JTextField();
	// Shows in the main view
	JList<Topic> topicsJList = new JList<>((Vector<Topic>) topicList);
	// Only used when adding/editing
	JComboBox<Topic> topicsComboBox;
	JList<Bookmark> bookmarkJList = new JList<>((Vector<Bookmark>) bookmarksList);

	static {
		appProperties = new Properties();
		InputStream is = BookmarksUI.class.getResourceAsStream("/application.properties");
		if (is == null) {
			throw new ExceptionInInitializerError("Could not find props file");
		}
		try {
			appProperties.load(is);
		} catch (IOException e) {
			throw new ExceptionInInitializerError("Could not read props file");
		}
	}

	public static void main(String[] args) {

		SwingUtilities.invokeLater(() -> {
			if (Desktop.isDesktopSupported()) {
				desktop = Desktop.getDesktop();
			} else {
				JOptionPane.showMessageDialog(null, "no desktop support");
				return;
			}

			new BookmarksUI().jf.setVisible(true);
		});
	}

	void eHandler(String attempted, Throwable errEvt) {
		Throwable cause = errEvt.getCause();
		String message = attempted + " failed: " +
				(cause == null ? errEvt : cause);
		JOptionPane.showMessageDialog(jf, message,
                    "Error", JOptionPane.ERROR_MESSAGE);
	}

	/** Massively-long constructor */
	private BookmarksUI() {
		jf.setLayout(new BorderLayout());
		jf.setDefaultCloseOperation(JFrame.EXIT_ON_CLOSE);
		final Image iconImage = getImage();
		jf.setIconImage(iconImage);
		JPanel mainPanel = new JPanel();
		mainPanel.setLayout(new GridLayout(1, 2));
		jf.add(BorderLayout.CENTER, mainPanel);
		topicsJList.setSelectedValue(null, false);

		currentThread().setUncaughtExceptionHandler((t, errEvt) -> {
			eHandler("Operation", errEvt);
            System.exit(1);
        });

		topicList.addAll(dao.topics());
		topicsComboBox = new JComboBox<>(topicList.toArray(new Topic[0]));
		topicsComboBox.setSelectedItem(null);
		JProgressBar progressBar = new JProgressBar(JProgressBar.HORIZONTAL);
		progressBar.setIndeterminate(true);
		JOptionPane pane = new JOptionPane();
		pane.add(progressBar);
		progressDialog = pane.createDialog(jf, "Loading Bookmarks...");
		progressDialog.add(progressBar);
		progressDialog.setSize(300, 100);

		// Controllers
		JMenuBar bar = new JMenuBar();
		jf.setJMenuBar(bar);

		bookmarkJList.addMouseMotionListener(new MouseMotionAdapter() {
			@Override
			public void mouseMoved(MouseEvent e) {
				Point point = e.getPoint();
				int index = bookmarkJList.locationToIndex(point);
				if (index == -1) {
					return;
				}
				// bookmarkJList.setSelectedIndex(index);
				Bookmark bookmark = bookmarksList.get(index);
				showStatus(bookmark.url());
			}
		});
		bookmarkJList.addMouseListener(new MouseAdapter() {
			@Override
			public void mouseExited(MouseEvent e) {
				showStatus("");
			}
		});

		JMenu fileMenu = new JMenu("File");
		bar.add(fileMenu);
		JMenuItem miImport = new JMenuItem("Import HTML...");
		miImport.addActionListener(e -> {

				var chooser = new JFileChooser();
				chooser.setFileSelectionMode(JFileChooser.FILES_ONLY);
				int returnVal = chooser.showOpenDialog(jf);
				if (returnVal == JFileChooser.APPROVE_OPTION) {
					File file = chooser.getSelectedFile();
					System.out.println("You chose " + file.getPath());
					int n = 0;
					try {
						n = new HtmlImporter().importAll(dao, new FileInputStream(file));
					} catch (Exception ex) {
						JOptionPane.showMessageDialog(jf, "Some import(s) failed: " + ex, "Problems", JOptionPane.ERROR_MESSAGE);
					}
					JOptionPane.showMessageDialog(jf, 
						String.format("Imported %d bookmarks from %s.", n, file), "OK", JOptionPane.INFORMATION_MESSAGE);
				} else {
					JOptionPane.showMessageDialog(jf, "You did not choose a file to import.", "No File", JOptionPane.WARNING_MESSAGE);
				}
		});
		fileMenu.add(miImport);
		JMenuItem exportSubMenu = new JMenu("Export HTML");
		JMenuItem miExportAll = new JMenuItem("All...");
		exportSubMenu.add(miExportAll);
		miExportAll.addActionListener(e -> doExport(Optional.empty()));
		JMenuItem miExportOne = new JMenuItem("Topic...");
		exportSubMenu.add(miExportOne);
		miExportOne.addActionListener(e -> {
			topicsComboBox = new JComboBox(topicList.toArray());
			JOptionPane.showMessageDialog(jf, topicsComboBox, "Topic to Export",
					JOptionPane.QUESTION_MESSAGE);
			if (topicsComboBox.getSelectedIndex() >= 0) {
				doExport(Optional.of((Topic) topicsComboBox.getSelectedItem()));
			}
		});
		fileMenu.add(exportSubMenu);
		fileMenu.addSeparator();
		JMenuItem miExitApp = new JMenuItem("Exit");
		fileMenu.add(miExitApp);
		miExitApp.addActionListener(e -> System.exit(0));

		JMenu editMenu = new JMenu("Edit");
		bar.add(editMenu);

		JMenuItem miSearch = new JMenuItem("Find...");
		editMenu.add(miSearch);
		miSearch.addActionListener(searchAction);

		JMenuItem miAddBookmark = new JMenuItem("Add Bookmark...");
		editMenu.add(miAddBookmark);
		ActionListener addBookmark = e -> {
			BookmarkEditPanel bmEditPanel = new BookmarkEditPanel(topicList);
			// May or may not have selected topic available
			if (topicsJList.getSelectedIndex() >= 0) {
				bmEditPanel.jComboBox.setSelectedIndex(topicsJList.getSelectedIndex());
			} else {
				bmEditPanel.jComboBox.setSelectedIndex(-1);
				bmEditPanel.jComboBox.setBackground(Color.RED);
			}
			int result = JOptionPane.showConfirmDialog(jf,
					bmEditPanel, "Add Bookmark", JOptionPane.OK_CANCEL_OPTION);
			if (result != JOptionPane.OK_OPTION) {
				return;
			}
			Topic topic = ((Topic) bmEditPanel.jComboBox.getSelectedItem());
			if (topic == null) {
				return;
			}
			Bookmark bm = new Bookmark(0, topic, bmEditPanel.textTF.getText(), bmEditPanel.urlTF.getText());
			try {
				dao.addBookmark(bm);
			} catch (Exception ex) {
				eHandler("Add", ex);
			}
			redisplayBookmarksList(topic);
			// Select the given topic
			for (int i = 0; i < topicList.size(); i++) {
				Topic t = topicList.get(i);
				if (t.id().equals(topic.id())) {
					topicsJList.setSelectedIndex(i);
					break;
				}
			}
			bookmarkJList.updateUI();
		};
		miAddBookmark.addActionListener(addBookmark);

		ActionListener addTopic = e -> {
			var topixEditPanel = new TopicsEditPanel();
			int result = JOptionPane.showConfirmDialog(jf,
					topixEditPanel, "Add Topic", JOptionPane.OK_CANCEL_OPTION);
			if (result != JOptionPane.OK_OPTION) {
				return;
			}
			Topic newTopic = new Topic(topixEditPanel.keyTF.getText(), topixEditPanel.textTF.getText());
			dao.addTopic(newTopic);
			redisplayTopicsList();
		};

		JMenuItem miAddTopic = new JMenuItem("Add Topic...");
		miAddTopic.addActionListener(addTopic);
		editMenu.add(miAddTopic);

		editMenu.addSeparator();
		JMenuItem miPrefs = new JMenuItem("Preferences...");
		miPrefs.setEnabled(false);
		editMenu.add(miPrefs);

		JMenu viewMenu = new JMenu("View");
		bar.add(viewMenu);
		final JMenuItem openAllInTopic = new JMenuItem("Open All in Topic");
		viewMenu.add(openAllInTopic);
		openAllInTopic.addActionListener(e -> {
			topicsComboBox = new JComboBox(topicList.toArray());
			JOptionPane.showMessageDialog(jf, topicsComboBox, "Topic to Open",
					JOptionPane.QUESTION_MESSAGE);
			final Optional<Topic> selectedTopic = Optional.of((Topic) topicsComboBox.getSelectedItem());
			if (selectedTopic.isEmpty()) {
				return;
			}
			final String topicName = selectedTopic.get().id();
			List<Bookmark> topical = dao.findBookmarksInTopic(topicName);
			if (topical.size() > 20) {
				JOptionPane.showMessageDialog(jf,
						String.format("Topic %s has %d bookmarks, too many to open at once, max %d",
								topicName, topical.size(), 20));
				return;	// Don't try!
			}
			for (Bookmark bm : topical) {
				// System.out.println("bm.toFullString() = " + bm.toDebugString());
				launchURL(bm.url());
			}
		});


		JMenu helpMenu = new JMenu("Help");
		bar.add(helpMenu);
		JMenuItem miAbout = new JMenuItem("About...");
		helpMenu.add(miAbout);
		miAbout.addActionListener(e -> JOptionPane.showMessageDialog(jf,
			String.format("""
			<b>Bookmarks Application %s</b>.
			Application from <a href="https://rejmi.net/">Rejminet Group Inc</a>.
		""", appProperties.getProperty("version"))));

		// Set up Drag-n-drop to move a bookmark to a new topic
		bookmarkJList.setDragEnabled(true);

		topicsJList.setDropMode(DropMode.ON);
		topicsJList.setTransferHandler(new MyTransferHandler());

		topicsJList.setBackground(Color.PINK);
		JScrollPane topicsScroll = new JScrollPane(topicsJList);
		mainPanel.add(topicsScroll);
		redisplayTopicsList();
		
		topicsJList.addListSelectionListener(e-> {
			if (e.getValueIsAdjusting())
				// Avoid doing the update twice
				return;
			redisplayBookmarksList(topicsJList.getSelectedValue());
		});

		JPopupMenu topicsPopup = new JPopupMenu("Topics") {
			@Override
			public void show(Component invoker, int x, int y) {
				int row = topicsJList.locationToIndex(new Point(x, y));
				if (row != -1) {
					topicsJList.setSelectedIndex(row);
				}
				super.show(invoker, x, y);
			}
		};
		topicsJList.setComponentPopupMenu(topicsPopup);

		JMenuItem miAddBookmark2 = new JMenuItem("Add Bookmark...");
		miAddBookmark2.addActionListener(addBookmark);
		topicsPopup.add(miAddBookmark2);

		JMenuItem miAddTopic2 = new JMenuItem("Add Topic...");
		miAddTopic2.addActionListener(addTopic);
		topicsPopup.add(miAddTopic2);

		JMenuItem editTopic = new JMenuItem("Edit Topic...");
		editTopic.addActionListener(e -> {
			var topixEditPanel = new TopicsEditPanel();
			int ix = topicsJList.getSelectedIndex();
			var topic = topicList.get(ix);
			topixEditPanel.keyTF.setText(topic.id());
			topixEditPanel.textTF.setText(topic.description());

			int result = JOptionPane.showConfirmDialog(jf,
					topixEditPanel, "Edit Topic", JOptionPane.OK_CANCEL_OPTION);
			if (result != JOptionPane.OK_OPTION) {
				return;
			}
			Topic newTopic = new Topic(topixEditPanel.keyTF.getText(), topixEditPanel.textTF.getText());
			dao.updateTopic(newTopic);
			redisplayTopicsList();
		});
		topicsPopup.add(editTopic);

		JMenuItem removeTopic = new JMenuItem("Remove Topic");
		removeTopic.addActionListener(e->{
			int ix = topicsJList.getSelectedIndex();
			var topic = topicList.get(ix);
			dao.removeTopic(topic);
		});
		topicsPopup.add(removeTopic);

		bookmarksList.add(new Bookmark(0, null, EMPTY_BOOKMARKS_LIST_MESSAGE, null));
		bookmarkJList.setBackground(Color.CYAN);
		mainPanel.add(new JScrollPane(bookmarkJList));
		bookmarkJList.addListSelectionListener(evt-> {
			if (evt.getValueIsAdjusting())
				// Avoid doing the update twice
				return;
			var urlStr = bookmarkJList.getSelectedValue().url();
			launchURL(urlStr);
		});

		jf.add(BorderLayout.SOUTH, status);

		JPopupMenu bookmarksPopup = new JPopupMenu("Bookmarks");
		JMenuItem editBookmark = new JMenuItem("Edit...");
		editBookmark.addActionListener(editBookmarkAction);
		bookmarksPopup.add(editBookmark);

		JMenuItem removeBookmark = new JMenuItem("Remove Bookmark");
		removeBookmark.addActionListener(e->{
			int ix = bookmarkJList.getSelectedIndex();
			if (ix == -1 || bookmarksList.isEmpty()) {
				// Worth a JOptionPane? Probably not
				return;
			}
			var bookmark = bookmarksList.get(ix);
			dao.removeBookmark(bookmark);
			redisplayBookmarksList(bookmark.topic());
		});
		bookmarksPopup.add(removeBookmark);
		JMenuItem miCopyLinkURL = new JMenuItem("Copy Link URL");
		miCopyLinkURL.addActionListener(e -> {
			int ix = bookmarkJList.getSelectedIndex();
			var bookmark = bookmarksList.get(ix);
			var selection = new StringSelection(bookmark.url());
			Toolkit.getDefaultToolkit().getSystemClipboard().setContents(selection, selection);
		});
		bookmarksPopup.add(miCopyLinkURL);
		JMenuItem miCopyLinkText = new JMenuItem("Copy Link Text");
		miCopyLinkText.addActionListener(e -> {
			int ix = bookmarkJList.getSelectedIndex();
			var bookmark = bookmarksList.get(ix);
			var selection = new StringSelection(bookmark.title());
			Toolkit.getDefaultToolkit().getSystemClipboard().setContents(selection, selection);
		});
		bookmarksPopup.add(miCopyLinkText);
		bookmarkJList.setComponentPopupMenu(bookmarksPopup);

		/* If network changes while starting, it's blank. Just iconify/open to update */
		jf.addWindowListener(new WindowAdapter() {
			@Override
			public void windowDeiconified(WindowEvent e) {
				redisplayTopicsList();
			}
		});

		// Global keyboard shortcuts
		jf.getRootPane().registerKeyboardAction(searchAction,
				KeyStroke.getKeyStroke(KeyEvent.VK_F, KeyEvent.CTRL_MASK),
				JComponent.WHEN_IN_FOCUSED_WINDOW);
		jf.getRootPane().registerKeyboardAction(addBookmark,
				KeyStroke.getKeyStroke(KeyEvent.VK_N, KeyEvent.CTRL_MASK),
				JComponent.WHEN_IN_FOCUSED_WINDOW);

		jf.setSize(WIDTH, HEIGHT);
		jf.setLocation(50, 50);
	}

	private static boolean shown = false;
	private void launchURL(String urlStr) {
		if (desktop.isSupported(Desktop.Action.BROWSE)) {
			try {
				desktop.browse(new URI(urlStr));
			} catch (IOException | URISyntaxException ex) {
				JOptionPane.showMessageDialog(jf, "Desktop.browse() failed: " + ex);
			}
		} else {
			if (!shown) {
				System.out.println(
						"Desktop doesn't support browse(); trying to view " + urlStr + " in " + FALLBACK_BROWSER);
				shown = true;
			}
			try {
				Runtime.getRuntime().exec(new String[]{FALLBACK_BROWSER, urlStr});
			} catch (IOException ex) {
				JOptionPane.showMessageDialog(jf,
					"Desktop.browse() not supported AND direct invocation failed: " + ex);
			}
		}
	}
	// End of crazy-long GUI constructor

	void doExport(Optional<Topic> opt) {
		try {
			var chooser = new JFileChooser();
			chooser.setFileSelectionMode(JFileChooser.FILES_ONLY);
			int returnVal = chooser.showOpenDialog(jf);
			if (returnVal == JFileChooser.APPROVE_OPTION) {
				File file = chooser.getSelectedFile();
				System.out.println("You chose a " +
						(file.isFile() ? "file" : "directory") +
						" named: " + file.getPath());
				new HtmlExporter().exportTopics(dao, new FileWriter(file), opt);
			} else {
				JOptionPane.showMessageDialog(jf, "You did not choose a filesystem object.");
			}
			JOptionPane.showMessageDialog(jf, "Export complete.");
		} catch (Exception ex) {
			JOptionPane.showMessageDialog(jf, "Export failed: " + ex,
					"Export failed", JOptionPane.ERROR_MESSAGE);
		}
	}

	/** Load an icon image */
	private Image getImage() {
        final String imgName = "/images/logo.png";
        URL imageURL = getClass().getResource(imgName);

		if (imageURL == null) {
			throw new IllegalArgumentException("No image: " + imgName);
		}
		return Toolkit.getDefaultToolkit().getImage(imageURL);
	}

	/** Progress Meter stuff */
	void startIndefiniteProgressBar() {
		new SwingWorker<Void, Void>() {
			@Override
			protected Void doInBackground() {
				progressDialog.setVisible(true);
				return null;
			}
			@Override
			protected void done() {
				super.done();
			}
		}.execute();
	}

	void stopIndefiniteProgressBar() {
		progressDialog.setVisible(false);
	}

	// More Actions
	boolean cancel;

	ActionListener searchAction = e -> {
		ClearableTextField searchField = new ClearableTextField("Search...", 20);
		searchField.setColumns(20);
		searchField.setText(lastSearchString);
        JCheckBox topicOnlyBox = new JCheckBox("In Current Topic Only");
        topicOnlyBox.setSelected(false); // Default to false
		JButton okBtn = new JButton("OK"), cnxBtn = new JButton("Cancel");

		// Create a dialog from scratch, not using JOptionPane
		JDialog dialog = new JDialog((Frame)null, "Search", true);

		// When either button is clicked, hide the dialog
		final ActionListener closeListener = evt -> dialog.setVisible(false);
		okBtn.addActionListener(closeListener);
		cnxBtn.addActionListener(closeListener);
		cnxBtn.addActionListener(cnxEvt -> cancel = true);

		JPanel panel = new JPanel(new ColumnLayout(ColumnLayout.Y_AXIS));
		panel.setFocusable(true);

		// Create an action for Esc
		Action escAction = new AbstractAction() {
			@Override
			public void actionPerformed(ActionEvent e) {
				cancel = true;
				dialog.setVisible(false);
			}
		};

		// Bind Esc to the action in the panel's input map
		panel.getInputMap(JComponent.WHEN_IN_FOCUSED_WINDOW).put(
			KeyStroke.getKeyStroke(KeyEvent.VK_ESCAPE, 0), "escAction"
		);
		panel.getActionMap().put("escAction", escAction);

		JPanel topPanel = new JPanel();
		topPanel.add(new JLabel("Search:"));
		topPanel.add(searchField);
		panel.add(topPanel);
		JPanel midPanel = new JPanel();
		midPanel.add(topicOnlyBox);
		panel.add(midPanel);
		JPanel btnPanel = new JPanel(new FlowLayout());
		btnPanel.add(okBtn);
		btnPanel.add(cnxBtn);
		panel.add(btnPanel);

		dialog.add(panel);
		dialog.pack();
		dialog.getRootPane().setDefaultButton(okBtn);
		dialog.setLocationRelativeTo(jf);

		// Request focus AFTER making the dialog visible
		// Use a Timer to wait a bit to ensure the OS has handed focus to the app
		Timer timer = new Timer(50, time_evt -> {
			searchField.requestFocusInWindow();
		});
		timer.setRepeats(false);
		timer.start();
		cancel = false;

		dialog.setVisible(true);

		String searchKW = searchField.getText();
		if (cancel || searchKW == null || searchKW.isBlank()) {
			return;
		}
		lastSearchString = searchKW;
		final Topic currentTopic = (Topic) (topicsJList.getSelectedValue());
		boolean limitToTopic = topicOnlyBox.isSelected();
		if (limitToTopic && null == currentTopic) {
			JOptionPane.showMessageDialog(jf, "Can't limit to topic, none selected", "Error", JOptionPane.ERROR_MESSAGE);
			return;
		}
		startIndefiniteProgressBar();
		System.out.printf("Search for %s, %s in topic %s\n", searchKW, limitToTopic?"Only":"Not only", currentTopic);
		List<Bookmark> searchResult = limitToTopic ?
				dao.findBookmarksByTextInTopic(searchKW, currentTopic.id()):
				dao.findBookmarksByText(searchKW);
		bookmarksList.clear();
		bookmarksList.addAll(searchResult);
		bookmarkJList.updateUI();
		stopIndefiniteProgressBar();
	};

	ActionListener editBookmarkAction = e -> {
		var bmEditPanel = new BookmarkEditPanel(topicList);
		int ix = bookmarkJList.getSelectedIndex();
		if (ix > bookmarksList.size()) {
			System.err.printf("BUG: edit: asked for item %d but bookmarksList.size() == %d\n",
					ix, bookmarksList.size());
			JOptionPane.showMessageDialog(jf, "Bug: Edit: Internal synch error.");
			return;
		}
		if (ix < 0) {
			JOptionPane.showMessageDialog(jf, "Nothing to edit");
            return;
        }
		var bookmark = bookmarksList.get(ix);
		if (bookmark.topic() == null) {
			JOptionPane.showMessageDialog(jf, "bookmark has no topic(): " + bookmark);
			return;
		}
		bmEditPanel.jComboBox.setSelectedItem(bookmark.topic());
		bmEditPanel.textTF.setText(bookmark.title());
		bmEditPanel.urlTF.setText(bookmark.url());

		int result = JOptionPane.showConfirmDialog(jf,
				bmEditPanel, "Edit Bookmark", JOptionPane.OK_CANCEL_OPTION);
		if (result != JOptionPane.OK_OPTION) {
			return;
		}
		Topic topic = ((Topic)bmEditPanel.jComboBox.getSelectedItem());
		if (topic == null) {
			topic = bookmark.topic();
		}
		Bookmark bm = bookmark.with(topic, bmEditPanel.textTF.getText(), bmEditPanel.urlTF.getText());
		dao.updateBookmark(bm);
		redisplayBookmarksList(topic);
	};

	void redisplayTopicsList() {
		topicList.clear();
		startIndefiniteProgressBar();
		topicList.addAll(dao.topics());
		topicsJList.updateUI();
		stopIndefiniteProgressBar();
	}

	void redisplayBookmarksList(Topic topic) {
		bookmarksList.clear();
		startIndefiniteProgressBar();
		bookmarksList.addAll(dao.findBookmarksInTopic(topic.id()));
		bookmarkJList.updateUI();
		stopIndefiniteProgressBar();
	}

	Bookmark bookmarkNameToBookmark(String title) {
		for (Bookmark t : bookmarksList)
			if (t.title().equals(title))
				return t;
		throw new IllegalStateException("bookmarkNameToBookmark: no match for " + title);
	}

	void showStatus(String msg) {
		status.setText(msg);
	}

	private static class TopicsEditPanel extends JPanel {
		
		JTextField keyTF;
		JTextField textTF;
		TopicsEditPanel() {
			add(new JLabel("Key:"));
			keyTF = new JTextField(20);
			add(keyTF);
			add(Box.createHorizontalStrut(15)); // spacer
			add(new JLabel("Text:"));
			textTF = new JTextField(20);
			add(textTF);
		}
	}

	private static class BookmarkEditPanel extends JPanel {

		JComboBox<Topic> jComboBox;
		JTextField urlTF;
		JTextField textTF;

		BookmarkEditPanel(List<Topic> topicList) {
			setLayout(new GridLayout(0, 1));
			JPanel topPanel = new JPanel();
			jComboBox = new JComboBox<>((Vector<Topic>)topicList);
			topPanel.add(jComboBox);
			topPanel.add(Box.createHorizontalStrut(15)); // spacer
			topPanel.add(new JLabel("URL:"));
			urlTF = new JTextField(20);
			topPanel.add(urlTF);
			topPanel.add(Box.createHorizontalStrut(15)); // spacer
			topPanel.add(new JLabel("Text:"));
			textTF = new JTextField(20);
			topPanel.add(textTF);

			var botPanel = new JPanel();
			var autoFromURLButton = new JButton("Auto Text from URL");
			botPanel.add(autoFromURLButton);
			autoFromURLButton.addActionListener(e -> {
				String urlText = urlTF.getText();
				try {
					textTF.setText(autoFromUrl(new URL(urlText)));
				} catch (MalformedURLException ex) {
					textTF.setText("Not a valid URL: " + urlText);
				}
			});

			var autoFromPageButton = new JButton("Auto Text from Page <title>");
			botPanel.add(autoFromPageButton);
			autoFromPageButton.addActionListener(e -> {
					String urlText = urlTF.getText();
					try {textTF.setText(autoFromPageTitle(new URL(urlText)));
					} catch (IOException ex) {
						textTF.setText("Not a valid URL: " + urlText);
					}
			});
			add(topPanel);
			add(botPanel);
			urlTF.requestFocusInWindow();
		}
	}

	static String autoFromUrl(URL url) {
		var path = url.getPath();
		var rest = path.replaceAll("/.*/", "");
		var words = rest.replaceAll("[-_]", " ");
		return words.length() > 0 ?
			Character.toUpperCase(words.charAt(0)) + words.substring(1) :
			"";
	}

	static String autoFromPageTitle(URL url) throws IOException {
		String pageText =
				new String(url.openConnection().getInputStream().readAllBytes())
						.replace('\n', ' ');
		if (!pageText.contains("<title>") || !pageText.contains("</title>")) {
			return MESSAGE_NO_TITLE;
		}
		String title = pageText
				.replaceFirst(".*<title>", "")
				.replaceAll("</title>.*", "");
		return Character.toUpperCase(title.charAt(0)) + title.substring(1);
	}

	private class MyTransferHandler extends TransferHandler {
		@Override
		public boolean canImport(TransferSupport support) {
			if (!support.isDrop()) {
				return false;
			}
			return support.isDataFlavorSupported(DataFlavor.stringFlavor);
		}
		@Override
		public boolean importData(TransferSupport support) {
			if (!canImport(support)) {
				return false;
			}

			try {
				String sourceStr =
						(String) support.getTransferable().getTransferData(DataFlavor.stringFlavor);
				Bookmark source = bookmarkNameToBookmark(sourceStr);
				var dl = (JList.DropLocation) support.getDropLocation();
				int index = dl.getIndex();
				Topic topic = topicList.get(index);
				dao.updateBookmark(source.with(topic));
				topicsJList.setSelectedIndex(index);
				redisplayBookmarksList(topic);
				return true;
			} catch (Exception e) {
				JOptionPane.showMessageDialog(jf, "Drag-and-drop failed: " + e);
				return false;
			}
		}
	}
}
