# Builds every Java service. Pick one with --target, e.g. podman build --target gateway .
FROM docker.io/library/maven:3.9-eclipse-temurin-25 AS build
WORKDIR /src
COPY . .
RUN --mount=type=cache,target=/root/.m2 mvn -q -T 4 -DskipTests package
# Libraries apart from our own code, so an update only replaces the small part
RUN for service in gateway library-service request-service watchlist-service; do \
      java -Djarmode=tools -jar $service/target/$service-*.jar extract --destination /out/$service \
      && mv /out/$service/$service-*.jar /out/$service/app.jar || exit 1; \
    done

FROM docker.io/library/eclipse-temurin:25-jre-alpine AS runtime
RUN adduser -D -H voltan
WORKDIR /app
USER voltan
ENTRYPOINT ["java", "-Xmx256m", "-jar", "app.jar"]

FROM runtime AS gateway
COPY --from=build /out/gateway/lib lib
COPY --from=build /out/gateway/app.jar .

FROM runtime AS library-service
COPY --from=build /out/library-service/lib lib
COPY --from=build /out/library-service/app.jar .

FROM runtime AS request-service
COPY --from=build /out/request-service/lib lib
COPY --from=build /out/request-service/app.jar .

FROM runtime AS watchlist-service
COPY --from=build /out/watchlist-service/lib lib
COPY --from=build /out/watchlist-service/app.jar .
