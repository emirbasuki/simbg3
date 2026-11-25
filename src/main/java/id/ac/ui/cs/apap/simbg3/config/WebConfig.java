package id.ac.ui.cs.apap.simbg3.config;

import id.ac.ui.cs.apap.simbg3.security.ApiKeyInterceptor;
import id.ac.ui.cs.apap.simbg3.security.JwtInterceptor;
import id.ac.ui.cs.apap.simbg3.security.RoleAuthorizationInterceptor;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Configuration;
import org.springframework.web.servlet.config.annotation.CorsRegistry;
import org.springframework.web.servlet.config.annotation.InterceptorRegistry;
import org.springframework.web.servlet.config.annotation.WebMvcConfigurer;

@Configuration
public class WebConfig implements WebMvcConfigurer {
    private final JwtInterceptor jwtInterceptor;
    private final ApiKeyInterceptor apiKeyInterceptor;
    private final RoleAuthorizationInterceptor roleAuthorizationInterceptor;
    private final String allowedOrigins;

    public WebConfig(JwtInterceptor jwtInterceptor, ApiKeyInterceptor apiKeyInterceptor,
                     RoleAuthorizationInterceptor roleAuthorizationInterceptor,
                     @Value("${app.cors.allowed-origin-patterns}") String allowedOrigins) {
        this.jwtInterceptor = jwtInterceptor;
        this.apiKeyInterceptor = apiKeyInterceptor;
        this.roleAuthorizationInterceptor = roleAuthorizationInterceptor;
        this.allowedOrigins = allowedOrigins;
    }

    @Override
    public void addInterceptors(InterceptorRegistry registry) {
        registry.addInterceptor(jwtInterceptor).addPathPatterns("/api/**")
                .excludePathPatterns("/api/internal/**");
        registry.addInterceptor(roleAuthorizationInterceptor).addPathPatterns("/api/**")
                .excludePathPatterns("/api/internal/**");
        registry.addInterceptor(apiKeyInterceptor).addPathPatterns("/api/internal/**");
    }

    @Override
    public void addCorsMappings(CorsRegistry registry) {
        registry.addMapping("/api/**").allowedOriginPatterns(allowedOrigins.split(","))
                .allowedMethods("GET", "POST", "PUT", "PATCH", "DELETE", "OPTIONS")
                .allowedHeaders("Authorization", "Content-Type", "X-API-KEY").allowCredentials(true);
    }
}

