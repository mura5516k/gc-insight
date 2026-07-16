# ビルドはホスト側で ./gradlew :api:bootJar 実行済みの前提（docker-compose参照）
FROM eclipse-temurin:17-jre
WORKDIR /app
COPY api/build/libs/api-*.jar app.jar
EXPOSE 8080
ENTRYPOINT ["java", "-jar", "/app/app.jar"]
