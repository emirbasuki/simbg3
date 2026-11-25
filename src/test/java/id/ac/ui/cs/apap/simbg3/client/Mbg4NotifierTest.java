package id.ac.ui.cs.apap.simbg3.client;
import static org.mockito.Mockito.*;
import id.ac.ui.cs.apap.simbg3.dto.DapurView;
import org.junit.jupiter.api.Test;
import org.springframework.http.client.JdkClientHttpRequestFactory;
class Mbg4NotifierTest {
 @Test void skipsWhenUrlIsBlankAndSuppressesUnavailableService(){
  var factory=new JdkClientHttpRequestFactory();var view=new DapurView("DPR1","Dapur","Alamat","Wilayah",500,"PIC","0812","AKTIF",null);
  new Mbg4Notifier(" ","secret",factory).notifyChanged(view);
  new Mbg4Notifier("http://127.0.0.1:1","secret",factory).notifyChanged(view);
 }
}
