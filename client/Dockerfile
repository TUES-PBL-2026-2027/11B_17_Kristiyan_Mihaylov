FROM node:22-alpine AS build
WORKDIR /workspace

COPY package.json package-lock.json ./
RUN npm ci --no-audit --no-fund

COPY . .
ARG EXPO_PUBLIC_API_URL=/
ENV EXPO_PUBLIC_API_URL=$EXPO_PUBLIC_API_URL CI=1 EXPO_NO_TELEMETRY=1
RUN npm run build:web

FROM nginxinc/nginx-unprivileged:1.29-alpine
ENV GATEWAY_URL=http://gateway:8080
COPY nginx.conf.template /etc/nginx/templates/default.conf.template
COPY --from=build /workspace/dist /usr/share/nginx/html

EXPOSE 8080
