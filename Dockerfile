# syntax=docker/dockerfile:1
# Multi-stage build: compile with the JDK, run on the smaller JRE image.
FROM eclipse-temurin:17-jdk-alpine AS build
WORKDIR /build
COPY src ./src
RUN mkdir -p out \
 && javac -d out $(find src/main/java -name '*.java') \
 && jar --create --file login-app.jar \
      --main-class com.aniruddha.loginapp.Main -C out .

FROM eclipse-temurin:17-jre-alpine
WORKDIR /app
COPY --from=build /build/login-app.jar ./login-app.jar
ENV PORT=8080
EXPOSE 8080
USER nobody
HEALTHCHECK --interval=30s --timeout=3s --start-period=5s --retries=3 \
  CMD wget -qO- http://127.0.0.1:8080/health || exit 1
ENTRYPOINT ["java", "-jar", "login-app.jar"]
