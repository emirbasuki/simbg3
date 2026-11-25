package id.ac.ui.cs.apap.simbg3.security;
import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;
import id.ac.ui.cs.apap.simbg3.api.ApiException;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Test;
import org.springframework.http.HttpStatus;
import org.springframework.mock.web.*;
class JwtInterceptorTest {
 JwtValidator validator=mock(JwtValidator.class);JwtInterceptor interceptor=new JwtInterceptor(validator);
 @AfterEach void clear(){ActorContext.clear();}
 @Test void allowsOptionsAndRejectsMalformedHeaders(){
  assertTrue(interceptor.preHandle(new MockHttpServletRequest("OPTIONS","/api/x"),new MockHttpServletResponse(),new Object()));
  for(String token:new String[]{null,"Basic abc","Bearer ","Bearer"}){
   var request=new MockHttpServletRequest();if(token!=null)request.addHeader("Authorization",token);
   assertEquals(HttpStatus.UNAUTHORIZED,assertThrows(ApiException.class,()->interceptor.preHandle(request,new MockHttpServletResponse(),new Object())).status());
  }
 }
 @Test void validatesAndClearsActorAfterRequest(){
  var actor=new Actor("u","user","Nama","ADMIN",null);when(validator.validate("signed")).thenReturn(actor);
  var request=new MockHttpServletRequest();request.addHeader("Authorization","Bearer signed");
  interceptor.preHandle(request,new MockHttpServletResponse(),new Object());assertEquals(actor,ActorContext.require());
  interceptor.afterCompletion(request,new MockHttpServletResponse(),new Object(),null);assertNull(ActorContext.current());verify(validator).validate("signed");
 }
}
