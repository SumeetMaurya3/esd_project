package com.esd.specialisation;

import javax.sql.DataSource;
import org.springframework.boot.CommandLineRunner;
import org.springframework.boot.SpringApplication;
import org.springframework.context.ApplicationContext;
import org.springframework.core.io.ClassPathResource;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.jdbc.datasource.init.ResourceDatabasePopulator;
import org.springframework.stereotype.Component;

@Component
public class CliRunner implements CommandLineRunner {
    private final JdbcTemplate jdbc;
    private final DataSource ds;
    private final ApplicationContext ctx;

    public CliRunner(JdbcTemplate jdbc, DataSource ds, ApplicationContext ctx) {
        this.jdbc = jdbc;
        this.ds = ds;
        this.ctx = ctx;
    }

    @Override
    public void run(String... a) {
        if (a.length == 0) return;
        int code = 0;
        try { exec(a); System.out.println("OK: " + String.join(" ", a)); }
        catch (Exception e) { System.err.println("ERROR: " + e.getMessage()); code = 1; }
        final int c = code;
        System.exit(SpringApplication.exit(ctx, () -> c));
    }

    private void need(String[] a, int n, String usage) {
        if (a.length != n) throw new IllegalArgumentException("Usage: " + usage);
    }

    private int count(String sql, Object... args) {
        Integer n = jdbc.queryForObject(sql, Integer.class, args);
        return n == null ? 0 : n;
    }

    private void notBlank(String v, String label) {
        if (v == null || v.isBlank()) throw new IllegalArgumentException(label + " must not be empty");
    }

    void exec(String... a) {
        switch (a[0]) {
            case "add-employee" -> {
                need(a, 4, "add-employee <googleEmail> \"<name>\" <department>   (department ADMIN = Admin role, anything else = Normal User)");
                if (!a[1].matches("^[^@\\s]+@[^@\\s]+\\.[^@\\s]+$")) throw new IllegalArgumentException("Invalid email: " + a[1]);
                notBlank(a[2], "name");
                notBlank(a[3], "department");
                jdbc.update("INSERT INTO employee(email,name,department) VALUES(?,?,?) "
                        + "ON CONFLICT (email) DO UPDATE SET name=EXCLUDED.name, department=EXCLUDED.department",
                        a[1].toLowerCase(), a[2], a[3].toUpperCase());
            }
            case "add-student" -> {
                need(a, 3, "add-student <rollNo> \"<name>\"");
                notBlank(a[1], "rollNo");
                notBlank(a[2], "name");
                jdbc.update("INSERT INTO student(roll_no,name) VALUES(?,?) ON CONFLICT DO NOTHING", a[1], a[2]);
            }
            case "add-domain" -> {
                need(a, 2, "add-domain \"<name>\"");
                notBlank(a[1], "name");
                jdbc.update("INSERT INTO domains(name) VALUES(?) ON CONFLICT DO NOTHING", a[1]);
            }
            case "add-specialisation" -> {
                need(a, 3, "add-specialisation \"<name>\" \"<domain>\"");
                if (count("SELECT COUNT(*) FROM domains WHERE name=?", a[2]) == 0) throw new IllegalArgumentException("Unknown domain: " + a[2]);
                notBlank(a[1], "name");
                jdbc.update("INSERT INTO specialisation(name,domain_id) SELECT ?, id FROM domains WHERE name=? ON CONFLICT DO NOTHING", a[1], a[2]);
            }
            case "add-course" -> {
                need(a, 5, "add-course <code> \"<name>\" <credits> \"<specialisation>\"");
                int credits;
                try { credits = Integer.parseInt(a[3]); } catch (NumberFormatException e) { throw new IllegalArgumentException("credits must be a whole number"); }
                if (credits <= 0) throw new IllegalArgumentException("credits must be greater than 0");
                if (count("SELECT COUNT(*) FROM specialisation WHERE name=?", a[4]) == 0) throw new IllegalArgumentException("Unknown specialisation: " + a[4]);
                notBlank(a[1], "code");
                notBlank(a[2], "name");
                jdbc.update("INSERT INTO course(code,name,credits,specialisation_id) SELECT ?,?,?,id FROM specialisation WHERE name=? ON CONFLICT DO NOTHING",
                        a[1], a[2], credits, a[4]);
            }
            case "enrol" -> {
                need(a, 3, "enrol <rollNo> <courseCode>");
                if (count("SELECT COUNT(*) FROM student WHERE roll_no=?", a[1]) == 0) throw new IllegalArgumentException("Unknown student: " + a[1]);
                if (count("SELECT COUNT(*) FROM course WHERE code=?", a[2]) == 0) throw new IllegalArgumentException("Unknown course: " + a[2]);
                jdbc.update("INSERT INTO student_course(student_id,course_id) SELECT s.id,c.id FROM student s, course c WHERE s.roll_no=? AND c.code=? ON CONFLICT DO NOTHING", a[1], a[2]);
            }
            case "seed" -> {
                need(a, 1, "seed");
                new ResourceDatabasePopulator(new ClassPathResource("db/insert_specialisation.sql")).execute(ds);
            }
            default -> throw new IllegalArgumentException("Unknown command: " + a[0]
                    + ". Commands: add-employee, add-student, add-domain, add-specialisation, add-course, enrol, seed");
        }
    }
}
