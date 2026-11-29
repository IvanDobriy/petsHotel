FROM eclipse-temurin:21-jdk-alpine AS build
WORKDIR /workspace
COPY gradlew build.gradle.kts settings.gradle.kts gradle.properties ./
COPY gradle/wrapper/ gradle/wrapper/
COPY src/ src/
RUN ./gradlew --no-daemon bootJar

FROM eclipse-temurin:21-jre-alpine
RUN apk add --no-cache wget fontconfig font-dejavu && addgroup -S app && adduser -S -G app app
WORKDIR /app
COPY --from=build /workspace/build/libs/danilchenko-0.0.1-SNAPSHOT.jar app.jar
USER app
EXPOSE 8080
ENTRYPOINT ["java", "-jar", "/app/app.jar"]
