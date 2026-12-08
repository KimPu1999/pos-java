FROM eclipse-temurin:21-jre
WORKDIR /app
COPY target/pos-system-*.jar app.jar
USER 10001
EXPOSE 8080
ENTRYPOINT ["java", "-XX:MaxRAMPercentage=75", "-jar", "/app/app.jar"]
