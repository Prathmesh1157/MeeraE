FROM tomcat:10.1-jdk21

RUN rm -rf /usr/local/tomcat/webapps/*

COPY . /tmp/repo
RUN mkdir -p /usr/local/tomcat/webapps/ROOT/WEB-INF/classes && \
    if [ -d /tmp/repo/src/main/webapp ]; then \
      cp -r /tmp/repo/src/main/webapp/. /usr/local/tomcat/webapps/ROOT/; \
    else \
      for d in WEB-INF META-INF assets client owner video; do \
        [ -d "/tmp/repo/$d" ] && cp -r "/tmp/repo/$d" /usr/local/tomcat/webapps/ROOT/; \
      done; \
      cp /tmp/repo/*.html /usr/local/tomcat/webapps/ROOT/ 2>/dev/null || true; \
    fi && \
    find /tmp/repo/src/main/java -name "*.java" > /tmp/sources.txt && \
    javac -encoding UTF-8 -source 21 -target 21 \
      -cp "/usr/local/tomcat/lib/servlet-api.jar:/usr/local/tomcat/webapps/ROOT/WEB-INF/lib/*" \
      -d /usr/local/tomcat/webapps/ROOT/WEB-INF/classes \
      @/tmp/sources.txt && \
    rm -rf /tmp/repo /tmp/sources.txt

ENV MEERAE_UPLOAD_DIR=/tmp/meerae_uploads

EXPOSE 8080

CMD ["sh", "-c", "sed -i \"s/port=\\\"8080\\\"/port=\\\"${PORT:-8080}\\\"/g\" /usr/local/tomcat/conf/server.xml && catalina.sh run"]
