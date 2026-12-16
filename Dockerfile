FROM docker.io/library/node:22-bookworm-slim AS front
WORKDIR /build/front
RUN npm install -g pnpm@10
COPY front/package.json front/pnpm-lock.yaml ./
RUN pnpm install --frozen-lockfile
COPY front/ ./
RUN bash scripts/publier.sh --schema-versionne

FROM docker.io/library/maven:3.9.11-eclipse-temurin-21 AS back
WORKDIR /build
COPY pom.xml ./
COPY src/main/ src/main/
COPY --from=front /build/front/bundle.html src/main/resources/static/index.html
RUN mvn -B -ntp -DskipTests package

FROM docker.io/library/eclipse-temurin:21-jre-alpine
WORKDIR /app
COPY --from=back --chmod=0444 /build/target/location-auto-*.jar application.jar
USER 10001:10001
EXPOSE 3000
ENTRYPOINT ["java", "-jar", "/app/application.jar"]
