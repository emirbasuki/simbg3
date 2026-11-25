package id.ac.ui.cs.apap.simbg3.model;

import static org.junit.jupiter.api.Assertions.*;

import java.time.ZoneId;
import org.junit.jupiter.api.Test;

class EntityTimestampTest {
    @Test
    void persistAndUpdateCallbacksMaintainJakartaTimestamps() throws Exception {
        Dapur dapur=new Dapur(); dapur.onCreate(); assertCreatedAndUpdated(dapur.getCreatedAt(),dapur.getUpdatedAt()); dapur.onUpdate(); assertJakarta(dapur.getUpdatedAt());
        Kurir kurir=new Kurir(); kurir.onCreate(); assertCreatedAndUpdated(kurir.getCreatedAt(),kurir.getUpdatedAt()); kurir.onUpdate(); assertJakarta(kurir.getUpdatedAt());
        Sekolah sekolah=new Sekolah(); sekolah.onCreate(); assertCreatedAndUpdated(sekolah.getCreatedAt(),sekolah.getUpdatedAt()); sekolah.onUpdate(); assertJakarta(sekolah.getUpdatedAt());
        JadwalDistribusi jadwal=new JadwalDistribusi(); jadwal.onCreate(); assertCreatedAndUpdated(jadwal.getCreatedAt(),jadwal.getUpdatedAt()); jadwal.onUpdate(); assertJakarta(jadwal.getUpdatedAt());
        Pengiriman pengiriman=new Pengiriman(); pengiriman.onCreate(); assertCreatedAndUpdated(pengiriman.getCreatedAt(),pengiriman.getUpdatedAt()); pengiriman.onUpdate(); assertJakarta(pengiriman.getUpdatedAt());
        RiwayatStatusPengiriman riwayat=new RiwayatStatusPengiriman(); riwayat.onCreate(); assertJakarta(riwayat.getCreatedAt()); assertEquals(riwayat.getCreatedAt(),riwayat.getTanggalPerubahan());
    }

    private void assertCreatedAndUpdated(java.time.OffsetDateTime created,java.time.OffsetDateTime updated) {
        assertNotNull(created); assertEquals(created,updated); assertJakarta(created);
    }

    private void assertJakarta(java.time.OffsetDateTime value) {
        assertEquals(ZoneId.of("Asia/Jakarta").getRules().getOffset(value.toInstant()),value.getOffset());
    }
}
