# Stage 1: build the jar inside Docker (no local Java or Maven needed)
FROM eclipse-temurin:21-jdk AS build
WORKDIR /build
COPY . .
RUN sh ./mvnw -B clean package -DskipTests

# Stage 2: run the jar on a JRE
FROM eclipse-temurin:21-jre
WORKDIR /app
COPY --from=build /build/target/*.jar app.jar
EXPOSE 8081
ENTRYPOINT ["java", "-jar", "app.jar"]
