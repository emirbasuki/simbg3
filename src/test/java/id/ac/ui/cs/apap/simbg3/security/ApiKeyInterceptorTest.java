package id.ac.ui.cs.apap.simbg3.security;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import id.ac.ui.cs.apap.simbg3.api.ApiException;
import org.junit.jupiter.api.Test;
import org.springframework.http.HttpStatus;
import org.springframework.mock.web.MockHttpServletRequest;
import org.springframework.mock.web.MockHttpServletResponse;

class ApiKeyInterceptorTest {
    private final ApiKeyInterceptor interceptor = new ApiKeyInterceptor("group-api-key-012345678901234567890");

    @Test
    void acceptsMatchingApiKey() throws Exception {
        var request = new MockHttpServletRequest("GET", "/api/internal/dapur");
        request.addHeader("X-API-KEY", "group-api-key-012345678901234567890");

        assertTrue(interceptor.preHandle(request, new MockHttpServletResponse(), new Object()));
    }

    @Test
    void rejectsMissingAndIncorrectApiKey() {
        var missing = new MockHttpServletRequest("GET", "/api/internal/dapur");
        var incorrect = new MockHttpServletRequest("GET", "/api/internal/dapur");
        incorrect.addHeader("X-API-KEY", "wrong-key");

        assertEquals(HttpStatus.UNAUTHORIZED, org.junit.jupiter.api.Assertions.assertThrows(ApiException.class,
                () -> interceptor.preHandle(missing, new MockHttpServletResponse(), new Object())).status());
        assertEquals(HttpStatus.UNAUTHORIZED, org.junit.jupiter.api.Assertions.assertThrows(ApiException.class,
                () -> interceptor.preHandle(incorrect, new MockHttpServletResponse(), new Object())).status());
    }

    @Test
    void permitsCorsPreflightWithoutApiKey() throws Exception {
        var request = new MockHttpServletRequest("OPTIONS", "/api/internal/dapur");
        assertTrue(interceptor.preHandle(request, new MockHttpServletResponse(), new Object()));
    }
}
