# --- Build stage ---
FROM eclipse-temurin:17-jdk-alpine AS build
WORKDIR /app
COPY src ./src
RUN mkdir -p out \
    && javac -d out src/Main.java \
    && cd out && jar cfe app.jar Main *.class

# --- Runtime stage ---
FROM eclipse-temurin:17-jre-alpine
WORKDIR /app
COPY --from=build /app/out/app.jar ./app.jar

# OpenShift runs containers with an arbitrary, randomly assigned UID
# (not necessarily 1001) that belongs to the root group (GID 0), and it
# ignores the USER directive's UID for that purpose. Making the app
# directory group-writable/readable keeps this image working under
# OpenShift's default restricted SCC as well as under plain Docker/Podman.
RUN chgrp -R 0 /app && chmod -R g=u /app

EXPOSE 8080
ENV PORT=8080
USER 1001

ENTRYPOINT ["java", "-jar", "app.jar"]
