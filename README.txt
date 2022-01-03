A quick-and-dirty desktop Bookmarks viewer.

Works by running a shell script that accesses the database
using psql over ssh to the server. Slow, but it basically works.

TODO:
	Both lists need to scroll fully at all sizes.

	Add a MenuBar with:
		 an Edit menu to:
			add new topics, new bookmarks
			Find in current topic bookmarks

	Resizing should work.

	Eliminate headers that get into the lists

	Right-click to edit topic names, bookmark descriptions

	Use DAO interface to use same UI with REST API
		Split into multiple files for this to work.
