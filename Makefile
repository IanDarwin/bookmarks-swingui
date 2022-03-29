install:
	mvn package install assembly:single
	cp target/*with-dep*.jar ~/lib
