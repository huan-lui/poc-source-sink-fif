
FROM eclipse-temurin:21-jre
WORKDIR /app
COPY build/libs/source.jar source.jar
ENTRYPOINT ["sh","-c","mkfifo -m 666 /pipes/data.pipe || true && java -jar source.jar > /pipes/data.pipe"]
