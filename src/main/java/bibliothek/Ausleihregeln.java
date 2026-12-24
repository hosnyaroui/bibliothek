package bibliothek;

import java.time.LocalDate;
import java.time.temporal.ChronoUnit;

/** Die Regeln der Bibliothek, ohne Datenbank. */
public final class Ausleihregeln {
    public static final int LEIHFRIST_TAGE = 28;
    public static final int MAX_AUSLEIHEN = 5;

    private Ausleihregeln() {}

    public static LocalDate faelligAm(LocalDate heute) {
        return heute.plusDays(LEIHFRIST_TAGE);
    }

    /** 0, solange die Frist noch läuft. Am Fälligkeitstag selbst ist es noch nicht zu spät. */
    public static long tageUeberfaellig(LocalDate faelligAm, LocalDate heute) {
        return Math.max(0, ChronoUnit.DAYS.between(faelligAm, heute));
    }

    public static void pruefeAusleihe(int freieExemplare, int offeneAusleihen, boolean hatUeberfaellige) {
        if (freieExemplare <= 0) throw new BibliothekException("Kein Exemplar verfügbar");
        if (hatUeberfaellige) throw new BibliothekException("Zuerst überfällige Bücher zurückgeben");
        if (offeneAusleihen >= MAX_AUSLEIHEN)
            throw new BibliothekException("Höchstens " + MAX_AUSLEIHEN + " Bücher gleichzeitig");
    }
}
