# syntax=docker/dockerfile:1

# Builds the application that APP names, from this folder:
#   docker build --build-arg APP=secret-provider .
# The tests need Docker themselves, so they run with ./mvnw verify instead of here.

FROM eclipse-temurin:25-jdk AS build
ARG APP
WORKDIR /workspace
COPY mvnw pom.xml ./
COPY .mvn .mvn
COPY security-app/pom.xml security-app/
COPY secret-provider/pom.xml secret-provider/
# Stops the build with this message when APP is not set
COPY ${APP:?Set-APP-to-security-app-or-secret-provider}/src ${APP}/src
RUN --mount=type=cache,target=/root/.m2 \
    ./mvnw -B -q -pl "${APP}" -am package -DskipTests \
    && cp "${APP}/target/${APP}.jar" app.jar

FROM eclipse-temurin:25-jre
# curl is for the health check in compose.yaml
RUN apt-get update \
    && apt-get install --yes --no-install-recommends curl \
    && rm -rf /var/lib/apt/lists/* \
    && groupadd --system app && useradd --system --gid app app
USER app
WORKDIR /app
COPY --from=build /workspace/app.jar app.jar
ENTRYPOINT ["java", "-jar", "app.jar"]
