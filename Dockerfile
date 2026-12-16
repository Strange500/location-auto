FROM docker.io/library/eclipse-temurin:21-jre-alpine
WORKDIR /app
COPY --chmod=0444 target/location-auto-*.jar application.jar
USER 10001:10001
EXPOSE 3000
ENTRYPOINT ["java", "-jar", "/app/application.jar"]
