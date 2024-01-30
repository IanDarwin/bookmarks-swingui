run:
	mvn compile exec:java

install:
	mvn package install assembly:single
	cp target/*with-dep*.jar ~/lib

run-exporter: install
	java -cp target/*with-dep*.jar bookmarks.io.HtmlExporter
	cp bookmarks.html ~/pvt/

export: run-exporter
	scp bookmarks.html dos:/var/www/htdocs/darwinsys.com/private/ian
export-local: run-exporter
	cp bookmarks.html /var/www/htdocs/darwinsys.com/private/ian
