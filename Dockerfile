FROM eclipse-temurin:21-jdk-alpine

WORKDIR /app

COPY target/PaymentService-*.jar app.jar

EXPOSE 8090

ENTRYPOINT ["java", "-jar", "app.jar"]