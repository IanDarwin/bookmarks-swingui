run:
	mvn compile exec:java

install:
	mvn package install assembly:single
	cp target/*with-dep*.jar ~/lib

export-bookmarks: install
	java -cp target/*with-dep*.jar bookmarks.HtmlExporter

run-exporter: install
	PATH=$PATH:~ian/scripts java -cp target/*with-dep*.jar bookmarks.HtmlExporter
	cp bookmarks.html ~/pvt/

export: run-exporter
	scp bookmarks.html dos:/var/www/htdocs/darwinsys.com/private/ian
export-local: run-exporter
	cp bookmarks.html /var/www/htdocs/darwinsys.com/private/ian
