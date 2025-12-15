
FROM eclipse-temurin:21-jre
WORKDIR /app
COPY build/libs/sink.jar sink.jar
ENTRYPOINT ["sh","-c","cat /pipes/data.pipe | java -jar sink.jar"]
