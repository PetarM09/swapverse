# One file for all services: SERVICE says which one ends up in the image. The build stage is shared.
FROM eclipse-temurin:21-jdk AS build
WORKDIR /src
COPY . .
RUN --mount=type=cache,target=/root/.m2 ./mvnw -B -q package -DskipTests -pl core,matching,notification -am

FROM eclipse-temurin:21-jre
ARG SERVICE
WORKDIR /app
RUN useradd --system --no-create-home swapverse
COPY --from=build /src/${SERVICE}/target/${SERVICE}.jar service.jar
USER swapverse
ENTRYPOINT ["java", "-jar", "service.jar"]
