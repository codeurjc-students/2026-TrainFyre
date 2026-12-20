ARG BUILD_IMAGE_FRONTEND=node:26.12.1-alpine
ARG BUILD_IMAGE_BACKEND=maven:3.10-eclipse-temurin-27
ARG RUNTIME_IMAGE=eclipse-temurin:27-jre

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

FROM ${RUNTIME_IMAGE} AS runtime

WORKDIR /app

COPY --from=build --chown=0:0 /layers/dependencies/ ./
COPY --from=build --chown=0:0 /layers/spring-boot-loader/ ./
COPY --from=build --chown=0:0 /layers/snapshot-dependencies/ ./
COPY --from=build --chown=0:0 /layers/application/ ./

USER 10001:10001

EXPOSE 443

ENTRYPOINT ["java", "-Dspring.aot.enabled=true", "-jar", "/app/application.jar"]
