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
COPY ${APP}/src ${APP}/src
RUN --mount=type=cache,target=/root/.m2 \
    ./mvnw -B -q -pl "${APP}" -am package -DskipTests \
    && cp "${APP}"/target/"${APP}"-*.jar app.jar

FROM eclipse-temurin:25-jre
RUN groupadd --system app && useradd --system --gid app app
USER app
WORKDIR /app
COPY --from=build /workspace/app.jar app.jar
ENTRYPOINT ["java", "-jar", "app.jar"]
