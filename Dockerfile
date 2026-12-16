FROM eclipse-temurin:21-jdk-noble AS build
WORKDIR /build

COPY --chmod=755 mvnw ./
COPY .mvn/ .mvn/
COPY pom.xml ./
COPY src/main/ src/main/
RUN --mount=type=cache,target=/root/.m2 ./mvnw -B -ntp -DskipTests package

FROM eclipse-temurin:21-jre-noble
WORKDIR /app

RUN useradd --system --user-group --home-dir /app study-notes \
    && install -d -o study-notes -g study-notes /app/.javamelody
COPY --from=build /build/target/*.jar study-notes.jar

USER study-notes
EXPOSE 8080
ENTRYPOINT ["java", "-jar", "study-notes.jar"]
