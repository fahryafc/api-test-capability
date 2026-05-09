FROM maven:3.9-eclipse-temurin-21-alpine AS build
WORKDIR /src
COPY service-a/pom.xml ./
RUN mvn -q -DskipTests dependency:go-offline
COPY service-a/src ./src
RUN mvn -q -DskipTests package

FROM eclipse-temurin:21-jre-alpine
RUN addgroup -S app && adduser -S app -G app
USER app
COPY --from=build /src/target/service-a-0.0.1-SNAPSHOT.jar /service-a.jar
EXPOSE 8080
ENTRYPOINT ["java", "-jar", "/service-a.jar"]
