package com.watercraft.api.log;

import com.watercraft.api.security.CurrentUserHolder;
import com.watercraft.service.AuthService;
import com.watercraft.service.LogService;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import org.springframework.stereotype.Component;
import org.springframework.util.StringUtils;
import org.springframework.web.method.HandlerMethod;
import org.springframework.web.servlet.HandlerInterceptor;

import java.util.Map;

/**
 * 操作日志。
 *
 * <p>用拦截器而不是 AOP：拦截器能拿到 {@code HttpServletRequest} 与耗时，
 * 也不用额外引 aspectj 依赖。
 *
 * <p>只记**写操作**（POST / PUT / DELETE）。读请求量太大，记下来全是噪音。
 *
 * <p>记录失败绝不影响业务：整段包在 try/catch 里，日志写不进去就丢掉。
 */
@Component
public class OperLogInterceptor implements HandlerInterceptor {

    /**
     * 业务异常的标记属性。
     *
     * <p>本项目约定业务错误用 HTTP 200 + body 里的 code 表达，拦截器看不到 body，
     * 所以由 {@code GlobalExceptionHandler} 处理异常时打一个标记，这里读它判定成败。
     */
    public static final String ERROR_ATTR = "wc.operLog.error";

    private static final String ATTR_START = "wc.operLog.start";
    private static final String ATTR_USER = "wc.operLog.user";
    private static final int PARAMS_MAX = 2000;

    /** 控制器 → 中文模块名；没登记的就直接用类名 */
    private static final Map<String, String> MODULES = Map.ofEntries(
            Map.entry("AuthController", "登录"),
            Map.entry("BlogArticleController", "文章"),
            Map.entry("BlogCategoryController", "分类"),
            Map.entry("BlogTagController", "标签"),
            Map.entry("WikiController", "词条"),
            Map.entry("LifeController", "生活记录"),
            Map.entry("WorkController", "作品"),
            Map.entry("ProfileController", "站点资料"),
            Map.entry("SystemUserController", "用户"),
            Map.entry("SystemRoleController", "角色"),
            Map.entry("SystemMenuController", "菜单"),
            Map.entry("DictController", "字典"),
            Map.entry("FileController", "文件"),
            Map.entry("MetaColumnController", "表字段")
    );

    private final LogService logService;

    public OperLogInterceptor(LogService logService) {
        this.logService = logService;
    }

    @Override
    public boolean preHandle(HttpServletRequest request, HttpServletResponse response, Object handler) {
        request.setAttribute(ATTR_START, System.currentTimeMillis());
        AuthService.AuthUser user = CurrentUserHolder.nullable();
        if (user != null) {
            request.setAttribute(ATTR_USER, user.userId() + "\u0001" + user.username());
        }
        return true;
    }

    @Override
    public void afterCompletion(HttpServletRequest request, HttpServletResponse response,
                                Object handler, Exception ex) {
        if (!isWrite(request) || !(handler instanceof HandlerMethod handlerMethod)) {
            return;
        }

        try {
            String module = MODULES.getOrDefault(handlerMethod.getBeanType().getSimpleName(),
                    handlerMethod.getBeanType().getSimpleName());
            Object userAttr = request.getAttribute(ATTR_USER);
            Long userId = null;
            String username = null;
            if (userAttr instanceof String text && text.contains("\u0001")) {
                String[] parts = text.split("\u0001", 2);
                userId = Long.valueOf(parts[0]);
                username = parts[1];
            }

            Object start = request.getAttribute(ATTR_START);
            int costMs = start instanceof Long begin
                    ? (int) Math.min(Integer.MAX_VALUE, System.currentTimeMillis() - begin)
                    : 0;

            // 只记 query string：请求体在进入控制器前已经被读掉了，拦截器再读会拿到空
            String params = request.getQueryString();
            if (params != null && params.length() > PARAMS_MAX) {
                params = params.substring(0, PARAMS_MAX);
            }

            logService.record(new LogService.OperLogEntry(
                    userId,
                    username,
                    module,
                    actionOf(request.getMethod()),
                    request.getMethod(),
                    request.getRequestURI(),
                    params,
                    costMs,
                    ex == null && response.getStatus() < 400
                            && request.getAttribute(ERROR_ATTR) == null,
                    clientIp(request)
            ));
        } catch (Exception ignored) {
            // 记日志失败不该把业务搞挂
        }
    }

    private static boolean isWrite(HttpServletRequest request) {
        String method = request.getMethod();
        return "POST".equals(method) || "PUT".equals(method) || "DELETE".equals(method)
                || "PATCH".equals(method);
    }

    private static String actionOf(String method) {
        return switch (method) {
            case "POST" -> "新增";
            case "PUT", "PATCH" -> "修改";
            case "DELETE" -> "删除";
            default -> method;
        };
    }

    /** 有反向代理时优先取 X-Forwarded-For 的第一段 */
    private static String clientIp(HttpServletRequest request) {
        String forwarded = request.getHeader("X-Forwarded-For");
        if (StringUtils.hasText(forwarded)) {
            int comma = forwarded.indexOf(',');
            return (comma > 0 ? forwarded.substring(0, comma) : forwarded).trim();
        }
        return request.getRemoteAddr();
    }
}
