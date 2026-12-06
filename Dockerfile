FROM maven:3.9.9-eclipse-temurin-21 AS build
WORKDIR /workspace
COPY pom.xml .
COPY src ./src
RUN for attempt in 1 2 3 4 5; do mvn -B -DskipTests package && exit 0; echo "Maven build failed (attempt ${attempt}/5); retrying in 15 seconds" >&2; sleep 15; done; exit 1

FROM eclipse-temurin:21-jre
WORKDIR /app
RUN useradd --system --uid 10001 --create-home nextstop
COPY --from=build /workspace/target/nextstop-1.0.0.jar /app/nextstop.jar
USER 10001
EXPOSE 8080
ENV SPRING_PROFILES_ACTIVE=prod
ENTRYPOINT ["java", "-XX:MaxRAMPercentage=75", "-jar", "/app/nextstop.jar"]
