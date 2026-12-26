# Etapa 1: build com Maven
FROM maven:3.9-eclipse-temurin-21 AS build
WORKDIR /src
COPY pom.xml .
RUN mvn -q -B dependency:go-offline
COPY src ./src
RUN mvn -q -B package -DskipTests

# Etapa 2: runtime só com JRE e usuário sem privilégios
FROM eclipse-temurin:21-jre
RUN useradd --system --no-create-home movieflix \
    && mkdir -p /lake/catalogo /lake/ingestao && chown -R movieflix /lake
WORKDIR /app
COPY --from=build /src/target/etl.jar etl.jar
USER movieflix
ENV LAKE_DIR=/lake
ENTRYPOINT ["java", "-jar", "etl.jar"]
