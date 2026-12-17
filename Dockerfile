FROM eclipse-temurin:17-jdk AS build
WORKDIR /src
COPY .mvn .mvn
COPY mvnw pom.xml ./
COPY speek-core/pom.xml speek-core/
COPY speek-api/pom.xml speek-api/
COPY speek-core/src speek-core/src
COPY speek-api/src speek-api/src
RUN chmod +x mvnw && ./mvnw -q -B package -pl speek-api -am -DskipTests

FROM eclipse-temurin:17-jre
RUN useradd --system --uid 10001 speek
WORKDIR /app
COPY --from=build /src/speek-api/target/speek-api-1.0.0.jar app.jar
USER speek
ENV JAVA_OPTS="-XX:MaxRAMPercentage=75 -XX:+UseSerialGC -Xss1m"
EXPOSE 8080
ENTRYPOINT ["sh", "-c", "exec java $JAVA_OPTS -jar app.jar"]
