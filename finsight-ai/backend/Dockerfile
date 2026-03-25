# ── Build stage ───────────────────────────────────────────────────────────────
FROM maven:3.9.6-eclipse-temurin-21 AS builder
WORKDIR /app
COPY pom.xml .
RUN mvn dependency:go-offline -q
COPY src ./src
RUN mvn clean package -DskipTests -q

# ── Runtime stage ─────────────────────────────────────────────────────────────
FROM eclipse-temurin:21-jre-alpine
WORKDIR /app
RUN addgroup -S finsight && adduser -S finsight -G finsight
COPY --from=builder /app/target/*.jar app.jar
RUN mkdir -p logs/sms && chown -R finsight:finsight /app
USER finsight
EXPOSE 8080
ENTRYPOINT ["java", "-Xms128m", "-Xmx384m", "-XX:TieredStopAtLevel=1", "-Dspring.jmx.enabled=false", "-jar", "app.jar"]