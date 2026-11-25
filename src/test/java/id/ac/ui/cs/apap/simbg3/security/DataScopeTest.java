package id.ac.ui.cs.apap.simbg3.security;
import static org.junit.jupiter.api.Assertions.*;
import id.ac.ui.cs.apap.simbg3.model.*;
import org.junit.jupiter.api.Test;
class DataScopeTest {
 @Test void appliesKitchenSchoolAndShipmentScopes(){
  Actor head=new Actor("h","h","H","KEPALA_SPPG","DPR1"); Actor operator=new Actor("o","o","O","OPERATOR_SEKOLAH",null,"SKL1");
  Dapur d=new Dapur();d.setId("DPR1"); Sekolah school=new Sekolah();school.setId("SKL1");school.setDapur(d);
  assertTrue(DataScope.canAccessSchool(head,school)); assertFalse(DataScope.canAccessSchool(head,new Sekolah()));
  assertTrue(DataScope.canAccessSchool(operator,school)); assertFalse(DataScope.canAccessSchool(operator,new Sekolah()));
  assertFalse(DataScope.canAccessSchool(new Actor("x","x","X","UNKNOWN",null),school));
  JadwalDistribusi schedule=new JadwalDistribusi();schedule.setDapur(d);assertTrue(DataScope.canAccessSchedule(head,schedule));
  Pengiriman p=new Pengiriman();p.setSekolah(school);p.setDapurId("DPR2");assertTrue(DataScope.canAccessShipment(operator,p));
  assertFalse(DataScope.canAccessShipment(head,p));
 }
}
