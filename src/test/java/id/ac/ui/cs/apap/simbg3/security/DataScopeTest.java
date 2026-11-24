package id.ac.ui.cs.apap.simbg3.security;

import static org.junit.jupiter.api.Assertions.*;
import id.ac.ui.cs.apap.simbg3.api.ApiException;
import id.ac.ui.cs.apap.simbg3.model.Dapur;
import id.ac.ui.cs.apap.simbg3.model.Pengiriman;
import id.ac.ui.cs.apap.simbg3.model.Sekolah;
import org.junit.jupiter.api.Test;
import org.springframework.http.HttpStatus;

class DataScopeTest {
    @Test
    void kitchenRolesOnlySeeTheirOwnKitchen() {
        Actor head = new Actor("u1", "head", "Head", "KEPALA_SPPG", "DPR0001");
        assertTrue(DataScope.canAccessKitchen(head, "DPR0001"));
        assertFalse(DataScope.canAccessKitchen(head, "DPR0002"));
        assertFalse(DataScope.canAccessKitchen(head, null));
        assertTrue(DataScope.canAccessKitchen(new Actor("a", "admin", "Admin", "ADMIN", null), "DPR0002"));
    }

    @Test
    void operatorCanOnlySeeAssignedSchoolShipment() {
        Sekolah school = new Sekolah();
        school.setOperatorSekolahId("usr-op1");
        Pengiriman shipment = new Pengiriman();
        shipment.setSekolah(school);
        Actor operator = new Actor("usr-op1", "op", "Operator", "OPERATOR_SEKOLAH", null);
        assertTrue(DataScope.canAccessShipment(operator, shipment));
        Actor another = new Actor("usr-op2", "op2", "Operator 2", "OPERATOR_SEKOLAH", null);
        assertFalse(DataScope.canAccessShipment(another, shipment));
    }

    @Test
    void operatorSchoolClaimScopesShipmentToSchoolId() {
        Sekolah school = new Sekolah(); school.setId("SKL0001");
        Pengiriman shipment = new Pengiriman(); shipment.setSekolah(school);
        Actor operator = new Actor("USR0001", "op", "Operator", "OPERATOR_SEKOLAH", null, "SKL0001");
        Actor anotherSchool = new Actor("USR0002", "op2", "Operator 2", "OPERATOR_SEKOLAH", null, "SKL0002");
        assertTrue(DataScope.canAccessShipment(operator, shipment));
        assertFalse(DataScope.canAccessShipment(anotherSchool, shipment));
    }

    @Test
    void requireScheduleRejectsOtherKitchenWithForbidden() {
        Dapur kitchen = new Dapur();
        kitchen.setId("DPR0002");
        id.ac.ui.cs.apap.simbg3.model.JadwalDistribusi schedule = new id.ac.ui.cs.apap.simbg3.model.JadwalDistribusi();
        schedule.setDapur(kitchen);
        Actor head = new Actor("u1", "head", "Head", "KEPALA_SPPG", "DPR0001");
        ApiException exception = assertThrows(ApiException.class, () -> DataScope.requireSchedule(head, schedule));
        assertEquals(HttpStatus.FORBIDDEN, exception.status());
    }
}
