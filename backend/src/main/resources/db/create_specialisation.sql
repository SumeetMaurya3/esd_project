-- create_specialisation.sql : tables, keys and constraints (idempotent)
CREATE TABLE IF NOT EXISTS employee(
  id         SERIAL PRIMARY KEY,
  email      VARCHAR(150) NOT NULL UNIQUE,
  name       VARCHAR(100) NOT NULL,
  department VARCHAR(50)  NOT NULL
);
CREATE TABLE IF NOT EXISTS student(
  id      SERIAL PRIMARY KEY,
  roll_no VARCHAR(30)  NOT NULL UNIQUE,
  name    VARCHAR(100) NOT NULL
);
CREATE TABLE IF NOT EXISTS domains(
  id   SERIAL PRIMARY KEY,
  name VARCHAR(100) NOT NULL UNIQUE
);
CREATE TABLE IF NOT EXISTS specialisation(
  id        SERIAL PRIMARY KEY,
  name      VARCHAR(100) NOT NULL UNIQUE,
  domain_id INT NOT NULL REFERENCES domains(id)
);
CREATE TABLE IF NOT EXISTS course(
  id                SERIAL PRIMARY KEY,
  code              VARCHAR(30)  NOT NULL UNIQUE,
  name              VARCHAR(150) NOT NULL,
  credits           INT NOT NULL CHECK (credits > 0),
  specialisation_id INT NOT NULL REFERENCES specialisation(id)
);
CREATE TABLE IF NOT EXISTS student_course(
  student_id INT NOT NULL REFERENCES student(id),
  course_id  INT NOT NULL REFERENCES course(id),
  PRIMARY KEY (student_id, course_id)
);
