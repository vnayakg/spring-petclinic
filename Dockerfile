# Container image for the Factory evaluation environment.
FROM eclipse-temurin:17-jdk AS build
WORKDIR /src
COPY . .
RUN ./mvnw -B -q package -DskipTests -Dspring-javaformat.skip=true -Dcheckstyle.skip=true

FROM eclipse-temurin:17-jre
WORKDIR /app
# Datadog APM tracer (traces, trace metrics, log-trace correlation).
# For repeatable runs, pin a specific version from Maven Central instead of "latest".
ADD https://dtdg.co/latest-java-tracer /opt/dd-java-agent.jar
COPY --from=build /src/target/*.jar /app/app.jar
ENV JAVA_TOOL_OPTIONS="-javaagent:/opt/dd-java-agent.jar"
EXPOSE 8080
ENTRYPOINT ["java", "-jar", "/app/app.jar"]
