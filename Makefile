run:
	mvn clean test exec:java
install:
	mvn clean package assembly:single
	ln -f target/bookmarks-swingui-1.0.0-SNAPSHOT-jar-with-dependencies.jar ~/lib
	cp scripts/bookmarksui ~/scripts/
