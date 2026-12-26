# Etapa 1: build com Maven
FROM maven:3.9-eclipse-temurin-21 AS build
WORKDIR /src
COPY pom.xml .
RUN mvn -q -B dependency:go-offline
COPY src ./src
RUN mvn -q -B package -DskipTests

# Etapa 2: runtime só com JRE e usuário sem privilégios
FROM eclipse-temurin:21-jre
RUN useradd --system --no-create-home movieflix
WORKDIR /app
COPY --from=build /src/target/movieflix-*.jar app.jar
USER movieflix
EXPOSE 8080
ENTRYPOINT ["java", "-XX:MaxRAMPercentage=75", "-jar", "app.jar"]
