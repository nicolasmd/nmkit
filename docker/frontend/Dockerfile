# Development image only: the React/Vite project will be generated in ./frontend.
FROM node:24-alpine

ARG UID=1000
ARG GID=1000

# The container runs as the host user so files written to the bind mount stay editable from the IDE.
RUN mkdir -p /home/dev /workspace \
    && chown -R ${UID}:${GID} /home/dev /workspace
ENV HOME=/home/dev

WORKDIR /workspace
