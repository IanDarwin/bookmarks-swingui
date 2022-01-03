A quick-and-dirty desktop Bookmarks viewer.

Works by running a shell script that accesses the database
using psql over ssh to the server. Slow, but it basically works.

TODO:
	Both lists need to scroll(!)

	Add a MenuBar and an Edit menu to at least add new topics, new bookmarks

	Resizing should work.

	Eliminate headers that get into the lists

	Right-click to edit topic names, bookmark descriptions

	Use DAO interface to use same UI with REST API
		Split into multiple files for this to work.
