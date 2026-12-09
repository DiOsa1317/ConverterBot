FROM eclipse-temurin:17-jre

WORKDIR /app

COPY target/EchoBot.jar app.jar

RUN mkdir -p /app/config /app/data

ENTRYPOINT ["java", "-jar", "app.jar"]