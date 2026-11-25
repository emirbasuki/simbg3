package id.ac.ui.cs.apap.simbg3.client;
import static org.junit.jupiter.api.Assertions.*;
import org.junit.jupiter.api.Test;
class ClientHttpConfigTest {
 @Test void buildsConfiguredRequestFactory(){
  var factory=new ClientHttpConfig().clientRequestFactory(3);
  assertNotNull(factory);
 }
}
