package com.esd.specialisation;

import com.google.api.client.googleapis.auth.oauth2.GoogleIdToken;
import com.google.api.client.googleapis.auth.oauth2.GoogleIdTokenVerifier;
import com.google.api.client.http.javanet.NetHttpTransport;
import com.google.api.client.json.gson.GsonFactory;
import java.io.IOException;
import java.security.GeneralSecurityException;
import java.time.Instant;
import java.time.temporal.ChronoUnit;
import java.util.Collections;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Service;

@Service
public class AuthService {
    private static final GsonFactory JSON = GsonFactory.getDefaultInstance();

    private final JdbcTemplate jdbc;
    private final String clientId;
    private final Map<String, Session> sessions = new ConcurrentHashMap<>();

    public AuthService(JdbcTemplate jdbc, @Value("${google.client-id:}") String clientId) {
        this.jdbc = jdbc;
        this.clientId = clientId;
    }

    /** Verifies the Google ID token, finds or creates the employee, derives the role and opens a session. */
    public Map<String, Object> loginWithGoogle(String idToken) {
        if (clientId.isBlank()) throw new ApiException(503, "Server is missing GOOGLE_CLIENT_ID");

        GoogleIdToken token;
        try {
            token = GoogleIdToken.parse(JSON, idToken);
        } catch (IOException | IllegalArgumentException e) {
            throw new ApiException(401, "Invalid Google sign-in token");
        }
        boolean ok;
        try {
            ok = new GoogleIdTokenVerifier.Builder(new NetHttpTransport(), JSON)
                    .setAudience(Collections.singletonList(clientId)).build().verify(token);
        } catch (GeneralSecurityException | IOException e) {
            throw new ApiException(503, "Could not reach Google to verify the sign-in. Try again.");
        }
        if (!ok) throw new ApiException(401, "Google sign-in could not be verified");

        GoogleIdToken.Payload p = token.getPayload();
        if (!Boolean.TRUE.equals(p.getEmailVerified()) || p.getEmail() == null)
            throw new ApiException(401, "Your Google email is not verified");
        String email = p.getEmail().toLowerCase();
        String name = p.get("name") instanceof String s && !s.isBlank() ? s : email;

        List<Map<String, Object>> rows = jdbc.queryForList("SELECT name, department FROM employee WHERE email=?", email);
        String department;
        if (rows.isEmpty()) {
            department = "GENERAL"; // first-time Google users are Normal Users
            jdbc.update("INSERT INTO employee(email,name,department) VALUES(?,?,?) ON CONFLICT DO NOTHING", email, name, department);
        } else {
            department = (String) rows.get(0).get("department");
            name = (String) rows.get(0).get("name");
        }
        String role = "ADMIN".equalsIgnoreCase(department) ? "ADMIN" : "USER";

        String sessionToken = UUID.randomUUID().toString();
        sessions.put(sessionToken, new Session(email, name, role, Instant.now().plus(8, ChronoUnit.HOURS)));
        return Map.of("token", sessionToken, "email", email, "name", name, "role", role);
    }

    public Session session(String token) {
        if (token == null) return null;
        Session s = sessions.get(token);
        if (s != null && s.expires().isBefore(Instant.now())) { sessions.remove(token); return null; }
        return s;
    }

    public void logout(String token) { if (token != null) sessions.remove(token); }
}
