# Compila Angular (configuración production -> environment.prod.ts) y lo sirve con nginx
FROM node:22-alpine AS build
WORKDIR /app
RUN npm install -g pnpm@11.1.3
COPY package.json pnpm-lock.yaml pnpm-workspace.yaml ./
RUN pnpm install --frozen-lockfile
COPY . .
RUN pnpm build

FROM nginx:1.27-alpine
COPY nginx.conf /etc/nginx/conf.d/default.conf
COPY --from=build /app/dist/torneo-frontend/browser /usr/share/nginx/html
EXPOSE 80
