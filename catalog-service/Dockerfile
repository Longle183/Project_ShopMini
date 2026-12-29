FROM maven:3.9.9-eclipse-temurin-21-alpine AS builder
WORKDIR /build

COPY pom.xml .
COPY common-lib common-lib
COPY catalog-service catalog-service

RUN mvn -B -q package -pl catalog-service -am -DskipTests

FROM eclipse-temurin:21-jre-alpine
WORKDIR /app

ENV JAVA_OPTS="-Xms64m -Xmx256m"
COPY --from=builder /build/catalog-service/target/catalog-service-*.jar app.jar

EXPOSE 8082
ENTRYPOINT ["sh", "-c", "java $JAVA_OPTS -jar /app/app.jar"]
