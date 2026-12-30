# Stage 1: Build multi-module Maven project
FROM maven:3.9.9-eclipse-temurin-17-alpine AS build
WORKDIR /workspace

COPY pom.xml .
COPY persistence/pom.xml persistence/pom.xml
COPY core/pom.xml core/pom.xml
COPY web/pom.xml web/pom.xml

RUN mvn dependency:go-offline -B

COPY persistence/src persistence/src
COPY core/src core/src
COPY web/src web/src

RUN mvn clean package -pl web -am -DskipTests -B

# Stage 2: Production runtime
FROM eclipse-temurin:17-jdk-alpine
WORKDIR /app

COPY --from=build /workspace/web/target/web-*.jar app.jar

EXPOSE 8080

ENTRYPOINT ["java", "-jar", "app.jar"]
