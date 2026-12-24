ARG BUILD_IMAGE_FRONTEND=node:26.12.1-alpine
ARG BUILD_IMAGE_BACKEND=maven:3.10-eclipse-temurin-27
ARG RUNTIME_IMAGE=eclipse-temurin:27-jre-alpine
ARG PMTILES_IMAGE=protomaps/go-pmtiles:v1.31.2

FROM ${BUILD_IMAGE_FRONTEND} AS frontend-build

WORKDIR /frontend

COPY frontend/package.json frontend/package-lock.json ./
RUN npm ci --ignore-scripts

COPY frontend/ ./
# The backend serves the SPA, so the API is on the same origin as the page.
# A relative path works behind any host (localhost, a tunnel or a domain).
ENV VITE_API_BASE_URL=/api/v2
RUN npm run build

FROM ${BUILD_IMAGE_BACKEND} AS build

WORKDIR /build

# Spring AOT decides at build time which beans exist, so an image only works with the profile it was built for.
ARG AOT_PROFILES=dev

COPY backend/TrainFyre/pom.xml .
COPY backend/TrainFyre/.mvn/ .mvn/
COPY backend/TrainFyre/src/main/ src/main/
COPY --from=frontend-build /frontend/dist/ src/main/resources/static/

RUN --mount=type=cache,id=trainfyre-maven,target=/root/.m2,sharing=locked \
    SPRING_PROFILES_ACTIVE="${AOT_PROFILES}" \
    mvn -B -ntp \
        -Pnative \
        -Dmaven.test.skip=true \
        -Djacoco.skip=true \
        package \
    && test -d target/spring-aot/main/classes \
    && cp target/*.jar application.jar \
    && java -Djarmode=tools \
        -jar application.jar \
        extract --layers --destination /layers \
    && test -s /layers/application/application.jar \
    && chmod -R a=rX /layers

FROM ${PMTILES_IMAGE} AS pmtiles

FROM ${RUNTIME_IMAGE} AS runtime

ARG AOT_PROFILES=dev
ENV SPRING_PROFILES_ACTIVE=${AOT_PROFILES}

# Heap: at most half of the memory limit of the container, because classes, compiled code and threads take about 300 MB more. When the
# application is idle, G1 collects every 20 seconds; it needs three collections to give the unused memory back to the system. If the heap
# is exhausted the process ends and Docker starts it again, instead of staying half alive.
ENV JDK_JAVA_OPTIONS="-XX:MaxRAMPercentage=50 -XX:InitialRAMPercentage=10 -XX:+UseG1GC -XX:G1PeriodicGCInterval=20000 -XX:MaxHeapFreeRatio=30 -XX:MinHeapFreeRatio=10 -XX:+ExitOnOutOfMemoryError"

WORKDIR /app

# The one-time container "basemap" of docker-compose.yml runs this script with this same image.
COPY --from=pmtiles /go-pmtiles /usr/local/bin/pmtiles
COPY --chmod=755 scripts/basemap.sh /usr/local/bin/basemap.sh

COPY --from=build --chown=0:0 /layers/dependencies/ ./
COPY --from=build --chown=0:0 /layers/spring-boot-loader/ ./
COPY --from=build --chown=0:0 /layers/snapshot-dependencies/ ./
COPY --from=build --chown=0:0 /layers/application/ ./

USER 10001:10001

# 443: HTTPS of the development profile. 8080: HTTP of the published version, behind the HTTPS proxy.
EXPOSE 443 8080

# The certificate of the development profile is self-signed, so there it is only checked that the server is listening: Tomcat opens the
# port when the application is ready.
HEALTHCHECK --interval=10s --timeout=5s --start-period=90s --retries=6 \
    CMD wget -q -O /dev/null http://127.0.0.1:8080/actuator/health \
     || nc -z 127.0.0.1 443 \
     || exit 1

ENTRYPOINT ["java", "-Dspring.aot.enabled=true", "-jar", "/app/application.jar"]
