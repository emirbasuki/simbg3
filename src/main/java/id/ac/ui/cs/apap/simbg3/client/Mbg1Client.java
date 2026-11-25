package id.ac.ui.cs.apap.simbg3.client;

import java.time.LocalDate;
import java.util.List;
import java.util.Map;

public interface Mbg1Client {
    List<Map<String, Object>> getApprovedMenus(String schoolId, String schoolLevel, LocalDate distributionDate);
}
