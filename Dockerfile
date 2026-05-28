FROM eclipse-temurin:17-jre-alpine

WORKDIR /app
COPY target/innovation-plan-system-0.0.1-SNAPSHOT.jar app.jar

EXPOSE 8080

ENV JAVA_OPTS="-Xmx384m -Xms128m"
ENV SERVER_PORT=8080
ENV SERVER_ADDRESS=0.0.0.0

ENTRYPOINT ["sh", "-c", "java $JAVA_OPTS -jar app.jar --server.port=$SERVER_PORT --server.address=$SERVER_ADDRESS"]
