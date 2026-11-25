package id.ac.ui.cs.apap.simbg3.security;

import id.ac.ui.cs.apap.simbg3.api.ApiException;
import org.springframework.http.HttpStatus;

public final class ActorContext {
    private static final ThreadLocal<Actor> CURRENT = new ThreadLocal<>();
    private ActorContext() { }

    public static void set(Actor actor) { CURRENT.set(actor); }
    public static void clear() { CURRENT.remove(); }
    public static Actor current() { return CURRENT.get(); }
    public static Actor require() {
        Actor actor = CURRENT.get();
        if (actor == null) throw new ApiException(HttpStatus.UNAUTHORIZED,
                "Unauthorized. silakan login terlebih dahulu");
        return actor;
    }
    public static void requireRole(String... roles) {
        Actor actor = require();
        for (String role : roles) if (role.equals(actor.role())) return;
        throw new ApiException(HttpStatus.FORBIDDEN, "Anda tidak memiliki akses ke resource ini.");
    }
}
