
FROM eclipse-temurin:21-jre
WORKDIR /app
COPY build/libs/sink.jar sink.jar
ENTRYPOINT ["sh","-c","mkfifo -m 666 /pipes/data.pipe || true && cat /pipes/data.pipe | java -jar sink.jar"]
