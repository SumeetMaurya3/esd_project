-- insert_specialisation.sql : sample data (safe to run more than once)
INSERT INTO domains(name) VALUES ('Computer Science'), ('Electronics') ON CONFLICT DO NOTHING;

INSERT INTO specialisation(name, domain_id)
SELECT v.name, d.id
FROM (VALUES ('AI','Computer Science'), ('Systems','Computer Science'), ('VLSI','Electronics')) AS v(name, domain)
JOIN domains d ON d.name = v.domain
ON CONFLICT DO NOTHING;

INSERT INTO course(code, name, credits, specialisation_id)
SELECT v.code, v.name, v.credits, sp.id
FROM (VALUES
  ('AI101','Machine Learning',4,'AI'), ('AI102','Deep Learning',4,'AI'),
  ('AI103','NLP',4,'AI'), ('AI104','Computer Vision',4,'AI'),
  ('AI105','Reinforcement Learning',4,'AI'), ('AI106','Probabilistic Models',4,'AI'),
  ('SY101','Operating Systems',4,'Systems'), ('SY102','Databases',4,'Systems'),
  ('SY103','Networks',4,'Systems'),
  ('VL101','Digital Design',6,'VLSI'), ('VL102','Analog Design',6,'VLSI'),
  ('VL103','CMOS Fabrication',6,'VLSI'), ('VL104','Physical Design',6,'VLSI')
) AS v(code, name, credits, spec)
JOIN specialisation sp ON sp.name = v.spec
ON CONFLICT DO NOTHING;

INSERT INTO student(roll_no, name) VALUES ('S001','Alice'), ('S002','Bob'), ('S003','Carol')
ON CONFLICT DO NOTHING;

INSERT INTO student_course(student_id, course_id)
SELECT s.id, c.id
FROM (VALUES
  ('S001','AI101'),('S001','AI102'),('S001','AI103'),('S001','AI104'),('S001','AI105'),('S001','AI106'),('S001','SY101'),
  ('S002','AI101'),('S002','AI102'),('S002','AI103'),('S002','SY101'),('S002','SY102'),('S002','SY103'),
  ('S003','VL101'),('S003','VL102'),('S003','VL103'),('S003','VL104')
) AS v(roll, code)
JOIN student s ON s.roll_no = v.roll
JOIN course c ON c.code = v.code
ON CONFLICT DO NOTHING;
