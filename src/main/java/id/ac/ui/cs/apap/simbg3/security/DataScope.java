package id.ac.ui.cs.apap.simbg3.security;

import id.ac.ui.cs.apap.simbg3.api.ApiException;
import id.ac.ui.cs.apap.simbg3.model.JadwalDistribusi;
import id.ac.ui.cs.apap.simbg3.model.Pengiriman;
import id.ac.ui.cs.apap.simbg3.model.Sekolah;
import org.springframework.http.HttpStatus;

public final class DataScope {
    private DataScope() { }

    public static boolean canAccessKitchen(Actor actor, String kitchenId) {
        return "ADMIN".equals(actor.role()) || "KOORDINATOR_BGN".equals(actor.role())
                || (("KEPALA_SPPG".equals(actor.role()) || "PETUGAS_SPPG".equals(actor.role()))
                && kitchenId != null && kitchenId.equals(actor.dapurId()));
    }

    public static boolean canAccessSchool(Actor actor, Sekolah school) {
        String kitchenId = school.getDapur() == null ? null : school.getDapur().getId();
        return switch (actor.role()) {
            case "ADMIN", "KOORDINATOR_BGN" -> true;
            case "KEPALA_SPPG" -> kitchenId != null && kitchenId.equals(actor.dapurId());
            case "PETUGAS_SPPG" -> kitchenId != null && kitchenId.equals(actor.dapurId());
            case "OPERATOR_SEKOLAH" -> actor.sekolahId() != null
                    ? actor.sekolahId().equals(school.getId())
                    : actor.id().equals(school.getOperatorSekolahId());
            default -> false;
        };
    }

    public static boolean canAccessSchedule(Actor actor, JadwalDistribusi schedule) {
        return canAccessKitchen(actor, schedule.getDapur().getId());
    }

    public static boolean canAccessShipment(Actor actor, Pengiriman shipment) {
        if ("OPERATOR_SEKOLAH".equals(actor.role())) {
            return actor.sekolahId() != null
                    ? actor.sekolahId().equals(shipment.getSekolah().getId())
                    : actor.id().equals(shipment.getSekolah().getOperatorSekolahId());
        }
        String kitchenId = shipment.getDapurId() != null ? shipment.getDapurId()
                : shipment.getJadwal().getDapur().getId();
        return canAccessKitchen(actor, kitchenId);
    }

    public static void requireSchedule(Actor actor, JadwalDistribusi schedule) {
        if (!canAccessSchedule(actor, schedule)) throw forbidden();
    }

    public static void requireKitchen(Actor actor, String kitchenId) {
        if (!canAccessKitchen(actor, kitchenId)) throw forbidden();
    }

    public static void requireShipment(Actor actor, Pengiriman shipment) {
        if (!canAccessShipment(actor, shipment)) throw forbidden();
    }

    public static ApiException forbidden() {
        return new ApiException(HttpStatus.FORBIDDEN, "Anda tidak memiliki akses ke resource ini.");
    }
}
