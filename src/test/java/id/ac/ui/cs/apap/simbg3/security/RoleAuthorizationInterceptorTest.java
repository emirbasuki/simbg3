package id.ac.ui.cs.apap.simbg3.security;
import static org.junit.jupiter.api.Assertions.*;
import id.ac.ui.cs.apap.simbg3.api.ApiException;
import id.ac.ui.cs.apap.simbg3.controller.HomeController;
import id.ac.ui.cs.apap.simbg3.controller.DapurManagementController;
import id.ac.ui.cs.apap.simbg3.service.HomeService;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Test;
import org.springframework.http.HttpStatus;
import org.springframework.mock.web.*;
import org.springframework.web.method.HandlerMethod;
class RoleAuthorizationInterceptorTest {
 RoleAuthorizationInterceptor interceptor=new RoleAuthorizationInterceptor(); HomeController controller=new HomeController(org.mockito.Mockito.mock(HomeService.class));
 @AfterEach void clear(){ActorContext.clear();}
 @Test void handlesOptionsNonMethodsAndAllowedRole() throws Exception {
  assertTrue(interceptor.preHandle(new MockHttpServletRequest("OPTIONS","/api/home"),new MockHttpServletResponse(),new Object()));
  assertTrue(interceptor.preHandle(new MockHttpServletRequest("GET","/"),new MockHttpServletResponse(),new Object()));
  ActorContext.set(new Actor("a","a","A","ADMIN",null));
  assertTrue(interceptor.preHandle(new MockHttpServletRequest("GET","/api/home"),new MockHttpServletResponse(),new HandlerMethod(controller,"get")));
 }
 @Test void rejectsUnknownAndDisallowedRoles() throws Exception {
  var req=new MockHttpServletRequest("GET","/api/dapur");var bean=new DapurManagementController(org.mockito.Mockito.mock(id.ac.ui.cs.apap.simbg3.service.DapurManagementService.class));var handler=new HandlerMethod(bean,DapurManagementController.class.getMethod("create",id.ac.ui.cs.apap.simbg3.dto.DapurPayload.class));
  ActorContext.set(new Actor("x","x","X","AHLI_GIZI",null));
  assertEquals(HttpStatus.FORBIDDEN,assertThrows(ApiException.class,()->interceptor.preHandle(req,new MockHttpServletResponse(),handler)).status());
  ActorContext.set(new Actor("x","x","X","INVALID",null));
  assertEquals(HttpStatus.FORBIDDEN,assertThrows(ApiException.class,()->interceptor.preHandle(req,new MockHttpServletResponse(),handler)).status());
  ActorContext.set(new Actor("x","x","X","OPERATOR_SEKOLAH",null));
  assertEquals(HttpStatus.FORBIDDEN,assertThrows(ApiException.class,()->interceptor.preHandle(req,new MockHttpServletResponse(),handler)).status());
 }
}
