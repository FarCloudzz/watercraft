# =============================================================================
# 后端运行镜像（不装 Maven / JDK 编译器，只跑现成 jar）
#
# 构建上下文是 deploy/ 目录，jar 由 deploy/scripts/deploy.ps1 在开发机编译后
# 放到 deploy/artifacts/app.jar。这样笔记本上不用装 JDK，也不用再拉一套 Maven 依赖。
# =============================================================================
FROM eclipse-temurin:21-jre-alpine

# tzdata：让容器内时区真的是 Asia/Shanghai，而不是只有 JAVA 的 user.timezone
RUN apk add --no-cache tzdata \
 && cp /usr/share/zoneinfo/Asia/Shanghai /etc/localtime \
 && echo "Asia/Shanghai" > /etc/timezone

ENV TZ=Asia/Shanghai \
    JAVA_OPTS="-XX:MaxRAMPercentage=50 -XX:+ExitOnOutOfMemoryError -Dfile.encoding=UTF-8 -Duser.timezone=Asia/Shanghai"

# 非 root 运行。上传目录必须在镜像里先建好并 chown，
# 这样 Docker 首次创建命名卷时会把属主继承过去，应用才有写权限。
RUN addgroup -S app && adduser -S -G app -h /app app

WORKDIR /app
COPY artifacts/app.jar /app/app.jar
RUN mkdir -p /app/uploads && chown -R app:app /app

USER app
EXPOSE 8082

# exec 让 java 成为 PID 1，docker stop 的信号才能直达 Spring 的优雅停机
ENTRYPOINT ["sh", "-c", "exec java $JAVA_OPTS -jar /app/app.jar"]
