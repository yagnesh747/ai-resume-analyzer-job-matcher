FROM maven:3.9.9-eclipse-temurin-21 AS build
WORKDIR /app
COPY pom.xml .
RUN mvn dependency:go-offline -B
COPY src ./src
COPY sample-data ./sample-data
RUN mvn package -DskipTests -B

FROM eclipse-temurin:21-jre-jammy
WORKDIR /app
COPY --from=build /app/target/ai-resume-analyzer-1.0.0.jar app.jar
COPY sample-data ./sample-data
EXPOSE 8080
ENTRYPOINT ["java", "-jar", "/app/app.jar"]
