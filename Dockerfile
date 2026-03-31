FROM eclipse-temurin:21-jre-alpine
VOLUME /tmp
ARG JAR_FILE=build/libs/*.jar
COPY ${JAR_FILE} app.jar
EXPOSE 8080
HEALTHCHECK --interval=30s --timeout=3s \
  CMD wget -q -O - http://localhost:8080/actuator/health | grep UP || exit 1
ENTRYPOINT ["java","-jar","/app.jar"]
