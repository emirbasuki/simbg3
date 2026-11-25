package id.ac.ui.cs.apap.simbg3.dto;

import java.util.List;

public record AuditTrailPageView(List<AuditTrailItemView> items, int page, int size, long totalElements) { }
