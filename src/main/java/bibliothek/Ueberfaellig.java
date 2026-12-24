package bibliothek;

import java.time.LocalDate;

public record Ueberfaellig(int ausleiheId, String titel, String mitglied, LocalDate faelligAm, long tage) {}
