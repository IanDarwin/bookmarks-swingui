run:
	mvn compile exec:java

install:
	mvn package install assembly:single
	cp target/*with-dep*.jar ~/lib

export-bookmarks: install
	java -cp target/*with-dep*.jar bookmarks.HtmlExporter
	cp bookmarks.html ~/pvt/
	scp bookmarks.html dos:/var/www/htdocs/darwinsys.com/private/ian
