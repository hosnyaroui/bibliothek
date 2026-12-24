package bibliothek;

import static org.junit.jupiter.api.Assertions.*;

import java.sql.Connection;
import java.sql.DriverManager;
import java.sql.SQLException;
import java.time.LocalDate;
import java.util.List;
import java.util.concurrent.Callable;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.Future;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.condition.EnabledIfEnvironmentVariable;

/** Läuft nur mit einer eigenen Test-Datenbank, weil vor jedem Test alle Tabellen geleert werden. */
@EnabledIfEnvironmentVariable(named = "TEST_DB_URL", matches = ".+")
class BibliothekTest {
    private static final LocalDate HEUTE = LocalDate.of(2027, 1, 4);
    private Connection db;
    private Bibliothek bibliothek;

    static Connection verbinde() throws SQLException {
        return DriverManager.getConnection(System.getenv("TEST_DB_URL"), "bibliothek", System.getenv("DB_PASSWORD"));
    }

    @BeforeEach
    void leeren() throws SQLException {
        db = verbinde();
        for (String tabelle : List.of("ausleihe", "buch", "mitglied")) {
            try (var st = db.createStatement()) {
                st.executeUpdate("DELETE FROM " + tabelle);
            }
        }
        bibliothek = new Bibliothek(db);
    }

    @AfterEach
    void schliessen() throws SQLException {
        db.close();
    }

    @Test
    void ausleihenUndZurueckgeben() throws SQLException {
        int buch = bibliothek.neuesBuch("Die Verwandlung", "Franz Kafka", 1);
        int anna = bibliothek.neuesMitglied("Anna");
        int ben = bibliothek.neuesMitglied("Ben");

        assertEquals(LocalDate.of(2027, 2, 1), bibliothek.ausleihen(buch, anna, HEUTE));
        assertEquals(0, bibliothek.suche("kafka").get(0).verfuegbar());
        assertThrows(BibliothekException.class, () -> bibliothek.ausleihen(buch, ben, HEUTE));

        bibliothek.zurueckgeben(buch, anna, HEUTE);
        assertEquals(1, bibliothek.suche("Verwandlung").get(0).verfuegbar());
        assertThrows(BibliothekException.class, () -> bibliothek.zurueckgeben(buch, anna, HEUTE));
    }

    @Test
    void ueberfaelligeBuecherSperrenNeueAusleihen() throws SQLException {
        int buch = bibliothek.neuesBuch("Momo", "Michael Ende", 2);
        int anna = bibliothek.neuesMitglied("Anna");
        bibliothek.ausleihen(buch, anna, HEUTE);

        LocalDate spaeter = HEUTE.plusDays(30);
        assertEquals(2, bibliothek.ueberfaellige(spaeter).get(0).tage());
        assertThrows(BibliothekException.class, () -> bibliothek.ausleihen(buch, anna, spaeter));
    }

    @Test
    void unbekannteNummernWerdenAbgelehnt() throws SQLException {
        int buch = bibliothek.neuesBuch("Momo", "Michael Ende", 1);
        assertThrows(BibliothekException.class, () -> bibliothek.ausleihen(-1, -1, HEUTE));
        assertThrows(BibliothekException.class, () -> bibliothek.ausleihen(buch, -1, HEUTE));
    }

    @Test
    void letztesExemplarGehtNurAnEinePerson() throws Exception {
        int buch = bibliothek.neuesBuch("Faust", "Goethe", 1);
        ExecutorService pool = Executors.newFixedThreadPool(8);
        Callable<Boolean> versuch = () -> {
            try (Connection eigene = verbinde()) {
                Bibliothek b = new Bibliothek(eigene);
                b.ausleihen(buch, b.neuesMitglied("Gast"), HEUTE);
                return true;
            } catch (BibliothekException keinExemplar) {
                return false;
            }
        };
        int erfolgreich = 0;
        for (Future<Boolean> f : pool.invokeAll(java.util.Collections.nCopies(8, versuch))) if (f.get()) erfolgreich++;
        pool.shutdown();
        assertEquals(1, erfolgreich);
    }
}
