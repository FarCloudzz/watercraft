# =============================================================================
# 前端运行镜像：nginx 托管 dist + 反代 /api
# dist 由 deploy/scripts/deploy.ps1 在开发机 `pnpm build` 后放到 deploy/artifacts/dist。
# =============================================================================
FROM nginx:stable-alpine

RUN rm -f /etc/nginx/conf.d/default.conf
COPY nginx/default.conf /etc/nginx/conf.d/default.conf
COPY artifacts/dist/ /usr/share/nginx/html/

EXPOSE 80
