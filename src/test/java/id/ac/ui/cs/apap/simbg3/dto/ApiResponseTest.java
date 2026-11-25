package id.ac.ui.cs.apap.simbg3.dto;

import static org.junit.jupiter.api.Assertions.*;

import java.time.ZoneId;
import org.junit.jupiter.api.Test;

class ApiResponseTest {
    @Test
    void createsSuccessCreatedAndCustomEnvelopesWithJakartaTimestamps() {
        var ok=ApiResponse.ok("payload");
        var created=ApiResponse.created("created");
        var custom=ApiResponse.of(503,"Layanan MBG2 tidak tersedia",null);

        assertEquals(200,ok.status());
        assertEquals("payload",ok.data());
        assertEquals(201,created.status());
        assertEquals("created",created.data());
        assertEquals(503,custom.status());
        assertNull(custom.data());
        assertEquals(ZoneId.of("Asia/Jakarta").getRules().getOffset(ok.timestamp().toInstant()),
                ok.timestamp().getOffset());
    }
}
