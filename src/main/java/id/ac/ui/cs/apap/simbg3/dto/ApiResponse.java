package id.ac.ui.cs.apap.simbg3.dto;
import java.time.OffsetDateTime;
import java.time.ZoneId;
public record ApiResponse<T>(int status, String message, OffsetDateTime timestamp, T data) {
    public static <T> ApiResponse<T> ok(T data) { return new ApiResponse<>(200,"Success",OffsetDateTime.now(ZoneId.of("Asia/Jakarta")),data); }
    public static <T> ApiResponse<T> created(T data) { return new ApiResponse<>(201,"Success",OffsetDateTime.now(ZoneId.of("Asia/Jakarta")),data); }
    public static <T> ApiResponse<T> of(int status, String message, T data) {
        return new ApiResponse<>(status, message, OffsetDateTime.now(ZoneId.of("Asia/Jakarta")), data);
    }
}

