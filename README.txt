= Bookmarks UI

A desktop Bookmarks viewer.

== Data Access

This version of the DAO Works by running a shell script that accesses the database
using psql over ssh to the server. Slow, but it basically works.

The same DAO interface will be used with the REST API
Will need to split into multiple files for this to work,
thus, no longer single-runnable-file .java

TODO:
	UI:
	    Need "indefinite progress" indicator for long tasks (export, ...)
		Don't open bookmark URL when right clicking (via isPopupTrigger()??)
		Add a listener(?) to show URL in bottom status bar.
		Scrolling doesn't fully show - last few lines missing
		Resizing should work.

	Menus:
		Implement remaining listeners

	Mouse over should show URL in bottom of window

