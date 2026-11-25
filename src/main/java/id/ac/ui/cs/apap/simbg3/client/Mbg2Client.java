package id.ac.ui.cs.apap.simbg3.client;

import java.time.OffsetDateTime;
import java.util.List;
import java.util.Map;

public interface Mbg2Client {
    List<Map<String, Object>> getSchools(OffsetDateTime updatedSince);
    Map<String, Object> getActiveRecipientSummary(String schoolId);
}
