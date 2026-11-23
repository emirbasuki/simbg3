package apap.ti._6.simbg3_2406421440_be.dto;
import java.time.OffsetDateTime;
import java.time.ZoneId;
public record ApiResponse<T>(int status, String message, OffsetDateTime timestamp, T data) {
    public static <T> ApiResponse<T> ok(T data) { return new ApiResponse<>(200,"Success",OffsetDateTime.now(ZoneId.of("Asia/Jakarta")),data); }
    public static <T> ApiResponse<T> created(T data) { return new ApiResponse<>(201,"Success",OffsetDateTime.now(ZoneId.of("Asia/Jakarta")),data); }
}
