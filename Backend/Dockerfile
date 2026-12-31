FROM maven:3.9-eclipse-temurin-25 AS construir
WORKDIR /api
COPY pom.xml checkstyle.xml ./
RUN mvn -B -ntp -q dependency:go-offline
COPY src src
# Las pruebas necesitan PostgreSQL; se corren con docker-compose.pruebas.yml.
RUN mvn -B -ntp -q package -DskipTests

FROM eclipse-temurin:25-jre
COPY --from=construir /api/target/nexora-api.jar /nexora-api.jar
USER 1000
ENTRYPOINT ["java", "-jar", "/nexora-api.jar"]
