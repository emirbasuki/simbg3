package id.ac.ui.cs.apap.simbg3.security;

import id.ac.ui.cs.apap.simbg3.api.ApiException;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Component;
import org.springframework.web.servlet.HandlerInterceptor;

@Component
public class JwtInterceptor implements HandlerInterceptor {
    private final JwtValidator validator;
    public JwtInterceptor(JwtValidator validator) { this.validator = validator; }

    @Override
    public boolean preHandle(HttpServletRequest request, HttpServletResponse response, Object handler) {
        if ("OPTIONS".equalsIgnoreCase(request.getMethod())) return true;
        String authorization = request.getHeader("Authorization");
        if (authorization == null || !authorization.startsWith("Bearer ")
                || authorization.length() <= 7) {
            throw new ApiException(HttpStatus.UNAUTHORIZED,
                    "Unauthorized. silakan login terlebih dahulu");
        }
        ActorContext.set(validator.validate(authorization.substring(7).trim()));
        return true;
    }

    @Override
    public void afterCompletion(HttpServletRequest request, HttpServletResponse response,
                                Object handler, Exception ex) {
        ActorContext.clear();
    }
}
