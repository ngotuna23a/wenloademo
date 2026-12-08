FROM tomcat:9.0-jdk17-temurin AS build
WORKDIR /workspace
COPY src/java/ src/java/
COPY web/ app/
RUN mkdir -p app/WEB-INF/classes \
    && find src/java -name '*.java' > sources.txt \
    && javac --release 17 -encoding UTF-8 -cp /usr/local/tomcat/lib/servlet-api.jar \
       -d app/WEB-INF/classes @sources.txt \
    && jar --create --file /workspace/ROOT.war -C app .

FROM tomcat:9.0-jdk17-temurin
COPY --from=build /workspace/ROOT.war /usr/local/tomcat/webapps/ROOT.war
COPY deployment/server.xml /usr/local/tomcat/conf/server.template.xml
COPY deployment/context.xml /usr/local/tomcat/conf/context.xml
COPY deployment/start.sh /usr/local/bin/start-shop
RUN chmod +x /usr/local/bin/start-shop
ENV JAVA_OPTS="-Xms32m -Xmx192m -Xss512k -XX:MaxMetaspaceSize=128m -XX:ReservedCodeCacheSize=48m -XX:ActiveProcessorCount=1 -XX:+UseSerialGC -XX:+ExitOnOutOfMemoryError -Dfile.encoding=UTF-8"
EXPOSE 8080
CMD ["/usr/local/bin/start-shop"]
