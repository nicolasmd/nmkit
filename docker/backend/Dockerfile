# Development image only: the Spring Boot project will be generated in ./backend.
FROM maven:3.9-eclipse-temurin-21

ARG UID=1000
ARG GID=1000

RUN apt-get update \
    && apt-get install -y --no-install-recommends curl \
    && rm -rf /var/lib/apt/lists/*

# The container runs as the host user so files written to the bind mount stay editable from the IDE.
RUN mkdir -p /home/dev/.m2 && chown -R ${UID}:${GID} /home/dev
ENV HOME=/home/dev \
    MAVEN_CONFIG=/home/dev/.m2

WORKDIR /workspace
