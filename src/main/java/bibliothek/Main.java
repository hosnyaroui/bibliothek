package bibliothek;

import java.sql.Connection;
import java.sql.DriverManager;
import java.sql.SQLException;
import java.time.LocalDate;
import java.util.Scanner;

/** Menü für die Konsole. */
public class Main {
    private static final String MENUE = """

            1 Buch suchen      2 Ausleihen        3 Zurückgeben
            4 Überfällige      5 Neues Buch       6 Neues Mitglied
            0 Beenden""";

    private final Bibliothek bibliothek;
    private final Scanner eingabe = new Scanner(System.in);

    Main(Bibliothek bibliothek) {
        this.bibliothek = bibliothek;
    }

    public static void main(String[] args) throws SQLException {
        String passwort = System.getenv("DB_PASSWORD");
        if (passwort == null) {
            System.err.println("Bitte die Umgebungsvariable DB_PASSWORD setzen.");
            System.exit(1);
        }
        String url = System.getenv().getOrDefault("DB_URL", "jdbc:mysql://localhost:3306/bibliothek");
        try (Connection db = DriverManager.getConnection(url, "bibliothek", passwort)) {
            new Main(new Bibliothek(db)).starte();
        }
    }

    void starte() throws SQLException {
        while (true) {
            System.out.println(MENUE);
            String wahl = frage("Auswahl");
            if (wahl.equals("0")) return;
            try {
                fuehreAus(wahl);
            } catch (NumberFormatException fehler) {
                System.out.println("Bitte eine Zahl eingeben.");
            } catch (BibliothekException fehler) {
                System.out.println("Nicht möglich: " + fehler.getMessage());
            }
        }
    }

    private void fuehreAus(String wahl) throws SQLException {
        LocalDate heute = LocalDate.now();
        switch (wahl) {
            case "1" -> bibliothek.suche(frage("Titel oder Autor")).forEach(b ->
                    System.out.printf("%d  %s, %s (%d von %d frei)%n",
                            b.id(), b.titel(), b.autor(), b.verfuegbar(), b.exemplare()));
            case "2" -> System.out.println("Fällig am "
                    + bibliothek.ausleihen(zahl("Buch-Nr."), zahl("Mitglied-Nr."), heute));
            case "3" -> {
                bibliothek.zurueckgeben(zahl("Buch-Nr."), zahl("Mitglied-Nr."), heute);
                System.out.println("Zurückgegeben.");
            }
            case "4" -> bibliothek.ueberfaellige(heute).forEach(u ->
                    System.out.printf("%s: %s, %d Tage zu spät%n", u.mitglied(), u.titel(), u.tage()));
            case "5" -> System.out.println("Buch-Nr. "
                    + bibliothek.neuesBuch(frage("Titel"), frage("Autor"), zahl("Exemplare")));
            case "6" -> System.out.println("Mitglied-Nr. " + bibliothek.neuesMitglied(frage("Name")));
            default -> System.out.println("Unbekannte Auswahl.");
        }
    }

    private String frage(String text) {
        System.out.print(text + ": ");
        return eingabe.hasNextLine() ? eingabe.nextLine().trim() : "0";
    }

    private int zahl(String text) {
        return Integer.parseInt(frage(text));
    }
}
