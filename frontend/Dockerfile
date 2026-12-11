# ---------- 建置 ----------
FROM docker.io/library/node:26-alpine AS build
WORKDIR /app

# 安裝套件
COPY package.json package-lock.json ./
RUN npm ci --no-audit --no-fund

# 打包（BUILD_MODE：dev / sit / prod）
COPY . .
ARG BUILD_MODE=dev
RUN npm run build:${BUILD_MODE}

# ---------- 執行 ----------
FROM docker.io/nginxinc/nginx-unprivileged:stable-alpine

# 容器啟動時以環境變數代入樣板，產生 /etc/nginx/conf.d/default.conf
COPY nginx/default.conf.template /etc/nginx/templates/default.conf.template
COPY --from=build /app/dist /usr/share/nginx/html

EXPOSE 8080
