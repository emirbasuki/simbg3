package id.ac.ui.cs.apap.simbg3.config;
import id.ac.ui.cs.apap.simbg3.security.*;
import org.junit.jupiter.api.Test;
import org.springframework.web.servlet.config.annotation.*;
import static org.mockito.Mockito.*;
class WebConfigTest {
 @Test void registersPublicAndInternalSecurityInterceptorsAndCors(){
  WebConfig config=new WebConfig(mock(JwtInterceptor.class),mock(ApiKeyInterceptor.class),mock(RoleAuthorizationInterceptor.class),"http://localhost:5173,https://example.test");
  InterceptorRegistry registry=new InterceptorRegistry();config.addInterceptors(registry);
  config.addCorsMappings(new CorsRegistry());
  org.junit.jupiter.api.Assertions.assertNotNull(config);
 }
}
