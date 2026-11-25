package id.ac.ui.cs.apap.simbg3.api;

import java.time.OffsetDateTime;
import java.time.ZoneId;

public record BaseResponse<T>(int status, String message, OffsetDateTime timestamp, T data) {
    public static <T> BaseResponse<T> of(int status, String message, T data) {
        return new BaseResponse<>(status, message, OffsetDateTime.now(ZoneId.of("Asia/Jakarta")), data);
    }
}
