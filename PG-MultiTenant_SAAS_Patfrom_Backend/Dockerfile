# # Use a Java 21 runtime image
# FROM eclipse-temurin:21-jre

# # Set working directory
# WORKDIR /app

# # Copy the built jar from the target folder
# COPY target/*.jar app.jar

# # Expose the Render port
# EXPOSE 10000

# # Run the application
# ENTRYPOINT ["java", "-jar", "/app/app.jar"]

# ---------- Build Stage ----------
FROM maven:3.9.9-eclipse-temurin-21 AS build

WORKDIR /app

COPY pom.xml .
COPY src ./src

RUN mvn clean package -DskipTests

# ---------- Runtime Stage ----------
FROM eclipse-temurin:21-jre

WORKDIR /app

COPY --from=build /app/target/*.jar app.jar

EXPOSE 10000

ENTRYPOINT ["java","-jar","app.jar"]