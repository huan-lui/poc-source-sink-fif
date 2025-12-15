
FROM eclipse-temurin:21-jre
WORKDIR /app
COPY build/libs/source.jar source.jar
ENTRYPOINT ["sh","-c","java -jar source.jar > /pipes/data.pipe"]
