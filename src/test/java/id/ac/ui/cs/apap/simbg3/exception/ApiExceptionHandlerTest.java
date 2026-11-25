package id.ac.ui.cs.apap.simbg3.exception;

import static org.junit.jupiter.api.Assertions.*;
import id.ac.ui.cs.apap.simbg3.api.ApiException;
import jakarta.validation.ConstraintViolationException;
import org.junit.jupiter.api.Test;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.http.HttpStatus;
import org.springframework.http.converter.HttpMessageNotReadableException;
import org.springframework.web.HttpRequestMethodNotSupportedException;
import org.springframework.web.bind.MissingServletRequestParameterException;
import java.util.NoSuchElementException;
import org.springframework.validation.MapBindingResult;

class ApiExceptionHandlerTest {
    ApiExceptionHandler handler=new ApiExceptionHandler();
    @Test void mapsCommonErrorsToBaseEnvelope() {
        assertEquals(403,handler.api(new ApiException(HttpStatus.FORBIDDEN,"denied")).getStatusCode().value());
        assertEquals("bad",handler.badRequest(new IllegalArgumentException("bad")).getBody().message());
        assertEquals(404,handler.notFound(new NoSuchElementException("gone")).getStatusCode().value());
        assertEquals("Endpoint tidak ditemukan",handler.notFoundRoute(new RuntimeException()).getBody().message());
        assertEquals(409,handler.conflict(new IllegalStateException("conflict")).getStatusCode().value());
        assertTrue(handler.dataConflict(new DataIntegrityViolationException("db")).getBody().message().contains("Data bertentangan"));
    }
    @Test void mapsMalformedUnsupportedAndUnexpectedErrors() {
        assertEquals(400,handler.malformedRequest(new HttpMessageNotReadableException("bad", null)).getStatusCode().value());
        var missing=new MissingServletRequestParameterException("dari","LocalDate");
        assertTrue(handler.malformedRequest(missing).getBody().message().contains("dari"));
        assertEquals(400,handler.malformedRequest(new ConstraintViolationException(java.util.Set.of())).getStatusCode().value());
        assertEquals(405,handler.methodNotAllowed(new HttpRequestMethodNotSupportedException("PATCH")).getStatusCode().value());
        assertEquals(500,handler.unexpected(new RuntimeException("boom")).getStatusCode().value());
    }

    @Test void reportsFieldValidationMessageAndUsesFallbackWhenThereAreNoFieldErrors() {
        var target=new java.util.HashMap<String,Object>();
        var binding=new MapBindingResult(target,"payload");
        binding.rejectValue("nama","NotBlank","must not be blank");
        var invalid=new org.springframework.web.bind.MethodArgumentNotValidException(null,binding);
        assertEquals("nama must not be blank",handler.validation(invalid).getBody().message());

        var empty=new org.springframework.web.bind.MethodArgumentNotValidException(null,
                new MapBindingResult(new java.util.HashMap<String,Object>(),"payload"));
        assertEquals("Data tidak valid",handler.validation(empty).getBody().message());
    }
}
