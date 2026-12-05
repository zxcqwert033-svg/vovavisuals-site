FROM eclipse-temurin:21-jdk-alpine
WORKDIR /app
COPY . .
RUN javac -encoding UTF-8 VovaWebServer.java
CMD ["java", "VovaWebServer"]
