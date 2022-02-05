= Bookmarks UI

A desktop Bookmarks editor and viewer. Easy to paste URLs into.
Written in Java, it uses the Desktop class to launch web pages (or other valid URLs)
in the user's chosen Browser application.

== Data Access

All access to data is via an implementation of the DAO interface.

This version of the DAO Works by running a shell script that accesses the database

A better implementation of the DAO interface will be written for use with the REST API

== TODO:

	UI:
	    Need "indefinite progress" indicator for long tasks (export, ...)
		Scrolling doesn't fully show - last few lines missing
		Resizing should work better.
	Multi-user access with authentication.
	Longer term:
		Browser plugin
