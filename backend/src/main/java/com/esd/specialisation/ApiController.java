package com.esd.specialisation;

import jakarta.servlet.http.HttpServletRequest;
import jakarta.validation.Valid;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api")
public class ApiController {
    record GoogleLogin(@NotBlank(message = "Google token is required") @Size(max = 5000, message = "Google token is too long") String idToken) {}

    private final JdbcTemplate jdbc;
    private final AuthService auth;

    public ApiController(JdbcTemplate jdbc, AuthService auth) { this.jdbc = jdbc; this.auth = auth; }

    @PostMapping("/auth/google")
    public Map<String, Object> google(@Valid @RequestBody GoogleLogin r) { return auth.loginWithGoogle(r.idToken()); }

    @GetMapping("/me")
    public Map<String, String> me(@RequestAttribute("session") Session s) {
        return Map.of("email", s.email(), "name", s.name(), "role", s.role());
    }

    @PostMapping("/logout")
    public void logout(HttpServletRequest req) { auth.logout(WebConfig.token(req)); }

    @GetMapping("/filters")
    public Map<String, Object> filters() {
        return Map.of(
            "domains", jdbc.queryForList("SELECT name FROM domains ORDER BY name"),
            "specialisations", jdbc.queryForList(
                "SELECT sp.name, d.name AS domain FROM specialisation sp JOIN domains d ON d.id=sp.domain_id ORDER BY sp.name"));
    }

    /** A student has a specialisation when the sum of credits of their courses in it is > 20. */
    @GetMapping("/specialisations")
    public List<Map<String, Object>> specialisations(
            @RequestParam(required = false) String domain,
            @RequestParam(required = false) String specialisation,
            @RequestParam(required = false) String student) {
        boolean hasDomain = domain != null && !domain.isBlank();
        boolean hasSpec = specialisation != null && !specialisation.isBlank();
        boolean hasStudent = student != null && !student.isBlank();

        if (hasStudent && student.length() > 100) throw new ApiException(400, "Student search text is too long (max 100)");
        if (hasDomain && count("SELECT COUNT(*) FROM domains WHERE name=?", domain) == 0)
            throw new ApiException(400, "Unknown domain: " + domain);
        if (hasSpec && count("SELECT COUNT(*) FROM specialisation WHERE name=?", specialisation) == 0)
            throw new ApiException(400, "Unknown specialisation: " + specialisation);
        if (hasDomain && hasSpec && count("SELECT COUNT(*) FROM specialisation sp JOIN domains d ON d.id=sp.domain_id WHERE sp.name=? AND d.name=?", specialisation, domain) == 0)
            throw new ApiException(400, "Specialisation " + specialisation + " does not belong to domain " + domain);

        StringBuilder sql = new StringBuilder("""
            SELECT s.roll_no AS "rollNo", s.name AS "studentName", d.name AS "domain",
                   sp.name AS "specialisation", SUM(c.credits) AS "credits"
            FROM student_course sc
            JOIN student s ON s.id = sc.student_id
            JOIN course c ON c.id = sc.course_id
            JOIN specialisation sp ON sp.id = c.specialisation_id
            JOIN domains d ON d.id = sp.domain_id
            WHERE 1=1""");
        List<Object> p = new ArrayList<>();
        if (hasDomain) { sql.append(" AND d.name = ?"); p.add(domain); }
        if (hasSpec) { sql.append(" AND sp.name = ?"); p.add(specialisation); }
        if (hasStudent) {
            sql.append(" AND (LOWER(s.name) LIKE ? OR LOWER(s.roll_no) LIKE ?)");
            String like = "%" + student.trim().toLowerCase() + "%";
            p.add(like); p.add(like);
        }
        sql.append(" GROUP BY s.roll_no, s.name, d.name, sp.name HAVING SUM(c.credits) > 20 ORDER BY s.roll_no, d.name, sp.name");
        return jdbc.queryForList(sql.toString(), p.toArray());
    }

    private int count(String sql, Object... args) {
        Integer n = jdbc.queryForObject(sql, Integer.class, args);
        return n == null ? 0 : n;
    }
}
