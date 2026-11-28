package id.ac.ui.cs.apap.simbg3.security;
import static org.junit.jupiter.api.Assertions.*;
import id.ac.ui.cs.apap.simbg3.model.*;
import org.junit.jupiter.api.Test;
class DataScopeTest {
 @Test void appliesKitchenSchoolAndShipmentScopes(){
  Actor head=new Actor("h","h","H","KEPALA_SPPG","DPR1"); Actor operator=new Actor("o","o","O","OPERATOR_SEKOLAH",null,"SKL1");
  Dapur d=new Dapur();d.setId("DPR1"); Sekolah school=new Sekolah();school.setId("SKL1");school.setDapur(d);
  assertTrue(DataScope.canAccessSchool(head,school)); assertFalse(DataScope.canAccessSchool(head,new Sekolah()));
  Dapur otherKitchen=new Dapur();otherKitchen.setId("DPR2");Sekolah otherSchool=new Sekolah();otherSchool.setDapur(otherKitchen);
  assertFalse(DataScope.canAccessSchool(head,otherSchool));
  assertTrue(DataScope.canAccessSchool(operator,school)); assertFalse(DataScope.canAccessSchool(operator,new Sekolah()));
  assertFalse(DataScope.canAccessSchool(new Actor("x","x","X","UNKNOWN",null),school));
  JadwalDistribusi schedule=new JadwalDistribusi();schedule.setDapur(d);assertTrue(DataScope.canAccessSchedule(head,schedule));
  Pengiriman p=new Pengiriman();p.setSekolah(school);p.setDapurId("DPR2");assertTrue(DataScope.canAccessShipment(operator,p));
  assertFalse(DataScope.canAccessShipment(head,p));
 }

 @Test void supportsOperatorIdFallbackAndShipmentKitchenFallback(){
  Sekolah school=new Sekolah();school.setId("SKL1");school.setOperatorSekolahId("USR1");
  Actor operatorWithoutSchoolClaim=new Actor("USR1","operator","Operator","OPERATOR_SEKOLAH",null,null);
  assertTrue(DataScope.canAccessSchool(operatorWithoutSchoolClaim,school));
  assertFalse(DataScope.canAccessSchool(new Actor("USR2","operator","Operator","OPERATOR_SEKOLAH",null,null),school));
  Dapur kitchen=new Dapur();kitchen.setId("DPR1");
  JadwalDistribusi schedule=new JadwalDistribusi();schedule.setDapur(kitchen);
  Pengiriman shipment=new Pengiriman();shipment.setSekolah(school);shipment.setJadwal(schedule);
  shipment.setDapurId(null);
  assertTrue(DataScope.canAccessShipment(new Actor("p","p","P","PETUGAS_SPPG","DPR1"),shipment));
  assertFalse(DataScope.canAccessKitchen(new Actor("p","p","P","PETUGAS_SPPG","DPR2"),"DPR1"));
  assertTrue(DataScope.canAccessSchool(new Actor("c","c","C","KOORDINATOR_BGN",null),school));
  school.setDapur(kitchen);
  assertTrue(DataScope.canAccessSchool(new Actor("p","p","P","PETUGAS_SPPG","DPR1"),school));
  Pengiriman operatorShipment=new Pengiriman();operatorShipment.setSekolah(school);
  assertTrue(DataScope.canAccessShipment(operatorWithoutSchoolClaim,operatorShipment));
 }
}
