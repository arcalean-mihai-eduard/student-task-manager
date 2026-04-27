# ---- Stage 1: Build ----
# Use a Maven + JDK image to compile the project and produce the JAR file
FROM maven:3.9.6-eclipse-temurin-17 AS build

# Set the working directory inside the container
WORKDIR /app

# Copy pom.xml first — this lets Docker cache the downloaded dependencies
# so they aren't re-downloaded every time you rebuild (speeds things up a lot)
COPY pom.xml .
RUN mvn dependency:go-offline -q

# Now copy the source code and build the JAR, skipping tests
# (tests use H2 in-memory DB and don't need to run inside the build container)
COPY src ./src
RUN mvn package -DskipTests -q

# ---- Stage 2: Run ----
# Use a lightweight JRE-only image to actually run the app.
# This keeps the final image small — no Maven, no source code, just the JAR.
FROM eclipse-temurin:17-jre

WORKDIR /app

# Copy only the built JAR from the build stage
COPY --from=build /app/target/*.jar app.jar

# Tell Docker this container listens on port 8080
EXPOSE 8080

# Command that runs when the container starts
ENTRYPOINT ["java", "-jar", "app.jar"]
