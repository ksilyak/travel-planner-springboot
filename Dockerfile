FROM eclipse-temurin:21-jdk AS build
WORKDIR /app

COPY travelplanner/pom.xml ./pom.xml
COPY travelplanner/.mvn ./.mvn
COPY travelplanner/mvnw ./mvnw
RUN chmod +x mvnw && ./mvnw -B -DskipTests dependency:go-offline

COPY travelplanner/src ./src
RUN ./mvnw -B -DskipTests package

FROM eclipse-temurin:21-jre
WORKDIR /app

RUN addgroup --system appgroup && adduser --system --ingroup appgroup appuser
COPY --from=build /app/target/travelplanner-0.0.1-SNAPSHOT.jar /app/app.jar

USER appuser
EXPOSE 8081
ENTRYPOINT ["java", "-XX:MaxRAMPercentage=75.0", "-jar", "/app/app.jar"]