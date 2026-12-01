FROM maven:3.9.9-eclipse-temurin-21 AS build
WORKDIR /build
COPY pom.xml .
COPY src ./src
ARG VAADIN_OFFLINE_KEY
ENV VAADIN_OFFLINE_KEY=${VAADIN_OFFLINE_KEY}
RUN mkdir -p /root/.vaadin && \
    if [ -n "$VAADIN_OFFLINE_KEY" ]; then printf '%s' "$VAADIN_OFFLINE_KEY" > /root/.vaadin/proKey; fi && \
    mvn -B -DskipTests -DskipITs -Dcyclonedx.skip=true -Pproduction clean package

FROM eclipse-temurin:21-jre
WORKDIR /app
COPY --from=build /build/target/*.jar app.jar
ENV PORT=8080
EXPOSE 8080
ENTRYPOINT ["sh","-c","java -Dserver.port=${PORT} -Dspring.profiles.active=${SPRING_PROFILES_ACTIVE:-production} -jar /app/app.jar"]
