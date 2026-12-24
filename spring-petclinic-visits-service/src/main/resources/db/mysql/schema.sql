CREATE DATABASE IF NOT EXISTS petclinic;

USE petclinic;

CREATE TABLE IF NOT EXISTS visits (
  id INT(4) UNSIGNED NOT NULL AUTO_INCREMENT PRIMARY KEY,
  pet_id INT(4) UNSIGNED NOT NULL,
  visit_date DATE,
  description VARCHAR(8192),
  FOREIGN KEY (pet_id) REFERENCES pets(id)
) engine=InnoDB;

CREATE TABLE IF NOT EXISTS appointments (
  id          INT UNSIGNED NOT NULL AUTO_INCREMENT PRIMARY KEY,
  vet_id      INT UNSIGNED NOT NULL,
  owner_id    INT UNSIGNED NOT NULL,
  pet_id      INT UNSIGNED NOT NULL,
  starts_at   DATETIME NOT NULL,
  CONSTRAINT uq_appointment_vet_start UNIQUE (vet_id, starts_at)
) ENGINE=InnoDB;
