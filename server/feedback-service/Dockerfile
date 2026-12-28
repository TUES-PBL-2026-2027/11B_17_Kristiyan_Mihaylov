FROM eclipse-temurin:25-jdk AS build
WORKDIR /workspace

COPY gradlew settings.gradle.kts ./
COPY gradle gradle
COPY auth-service/build.gradle.kts auth-service/
COPY gateway/build.gradle.kts gateway/
COPY company-service/build.gradle.kts company-service/
COPY job-service/build.gradle.kts job-service/
COPY feedback-service/build.gradle.kts feedback-service/
COPY notification-service/build.gradle.kts notification-service/
RUN chmod +x gradlew && ./gradlew :feedback-service:dependencies --no-daemon > /dev/null

COPY feedback-service/src feedback-service/src
RUN ./gradlew :feedback-service:bootJar --no-daemon -x test

FROM eclipse-temurin:25-jre
WORKDIR /app

RUN useradd --system --uid 1001 spring
COPY --from=build /workspace/feedback-service/build/libs/*.jar app.jar
USER spring

EXPOSE 8084
ENTRYPOINT ["java", "-XX:MaxRAMPercentage=75", "-jar", "app.jar"]
