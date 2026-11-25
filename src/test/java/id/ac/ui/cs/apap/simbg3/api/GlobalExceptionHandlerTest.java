package id.ac.ui.cs.apap.simbg3.api;
import static org.junit.jupiter.api.Assertions.*;
import org.junit.jupiter.api.Test;
import org.springframework.http.HttpStatus;
import org.springframework.validation.MapBindingResult;
class GlobalExceptionHandlerTest {
 GlobalExceptionHandler handler=new GlobalExceptionHandler();
 @Test void returnsBaseResponsesForApiValidationAndUnexpectedErrors(){
  var denied=handler.handleApi(new ApiException(HttpStatus.FORBIDDEN,"denied"));assertEquals(403,denied.getBody().status());
  var bad=handler.handleBadRequest(new IllegalArgumentException("bad"));assertEquals(400,bad.getBody().status());
  var unknown=handler.handleUnexpected(new RuntimeException("oops"));assertEquals(500,unknown.getBody().status());
 }

 @Test void extractsFirstBeanValidationMessage(){
  var target=new java.util.HashMap<String,Object>();var binding=new MapBindingResult(target,"payload");
  binding.rejectValue("nama","NotBlank","wajib diisi");
  var invalid=new org.springframework.web.bind.MethodArgumentNotValidException(null,binding);
  assertEquals("wajib diisi",handler.handleBadRequest(invalid).getBody().message());
 }
}
