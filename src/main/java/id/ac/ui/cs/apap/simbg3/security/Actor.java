package id.ac.ui.cs.apap.simbg3.security;

public record Actor(String id, String username, String name, String role, String dapurId, String sekolahId) {
    public Actor(String id, String username, String name, String role, String dapurId) {
        this(id, username, name, role, dapurId, null);
    }
}
