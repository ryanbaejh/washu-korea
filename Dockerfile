FROM eclipse-temurin:21-jdk AS build
WORKDIR /build

COPY .mvn .mvn
COPY mvnw pom.xml ./
RUN sed -i 's/\r$//' mvnw

COPY src src
RUN sh ./mvnw -B -DskipTests package

FROM eclipse-temurin:21-jre
WORKDIR /app

COPY --from=build /build/target/community-0.0.1-SNAPSHOT.jar app.jar

USER 10001:10001
ENTRYPOINT ["java", "-jar", "/app/app.jar"]