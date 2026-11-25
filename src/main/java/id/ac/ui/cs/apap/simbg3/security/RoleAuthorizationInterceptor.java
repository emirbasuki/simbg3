package id.ac.ui.cs.apap.simbg3.security;

import id.ac.ui.cs.apap.simbg3.api.ApiException;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Component;
import org.springframework.web.method.HandlerMethod;
import org.springframework.web.servlet.HandlerInterceptor;

import java.util.Set;

@Component
public class RoleAuthorizationInterceptor implements HandlerInterceptor {
    private static final Set<String> KNOWN_ROLES = Set.of("ADMIN", "KOORDINATOR_BGN", "KEPALA_SPPG",
            "AHLI_GIZI", "PETUGAS_SPPG", "OPERATOR_SEKOLAH");

    @Override
    public boolean preHandle(HttpServletRequest request, HttpServletResponse response, Object handler) {
        if ("OPTIONS".equalsIgnoreCase(request.getMethod())) return true;
        if (!(handler instanceof HandlerMethod method)) return true;
        Actor actor = ActorContext.require();
        if (!KNOWN_ROLES.contains(actor.role()) || "AHLI_GIZI".equals(actor.role())) throw forbidden();
        RequireRoles roles = method.getMethodAnnotation(RequireRoles.class);
        if (roles == null) roles = method.getBeanType().getAnnotation(RequireRoles.class);
        if (roles != null && java.util.Arrays.stream(roles.value()).noneMatch(actor.role()::equals)) {
            throw forbidden();
        }
        return true;
    }

    private ApiException forbidden() {
        return new ApiException(HttpStatus.FORBIDDEN, "Anda tidak memiliki akses ke resource ini.");
    }
}
