A quick-and-dirty desktop Bookmarks viewer.

Works by running a shell script that accesses the database
using psql over ssh to the server. Slow, but it basically works.

TODO:
	Scrolling doesn't fully show - last few lines missing

	Menus:
		Implement listeners
		Need a "Find in current topic bookmarks" item - in popup or in JMenuBar

	Resizing should work.

	Right-click to edit topic names, bookmark descriptions

	Use DAO interface to use same UI with REST API
		Split into multiple files for this to work.
