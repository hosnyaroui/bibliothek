CREATE TABLE buch (
  id        INT AUTO_INCREMENT PRIMARY KEY,
  titel     VARCHAR(200) NOT NULL,
  autor     VARCHAR(200) NOT NULL,
  exemplare INT NOT NULL CHECK (exemplare > 0)
);

CREATE TABLE mitglied (
  id   INT AUTO_INCREMENT PRIMARY KEY,
  name VARCHAR(200) NOT NULL
);

CREATE TABLE ausleihe (
  id              INT AUTO_INCREMENT PRIMARY KEY,
  buch_id         INT NOT NULL,
  mitglied_id     INT NOT NULL,
  faellig_am      DATE NOT NULL,
  zurueck_am      DATE NULL,
  FOREIGN KEY (buch_id) REFERENCES buch (id),
  FOREIGN KEY (mitglied_id) REFERENCES mitglied (id)
);
