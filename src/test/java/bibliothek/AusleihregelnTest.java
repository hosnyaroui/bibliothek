package bibliothek;

import static org.junit.jupiter.api.Assertions.*;

import java.time.LocalDate;
import org.junit.jupiter.api.Test;

class AusleihregelnTest {
    private final LocalDate frist = LocalDate.of(2027, 1, 10);

    @Test
    void amFaelligkeitstagIstEsNochNichtZuSpaet() {
        assertEquals(0, Ausleihregeln.tageUeberfaellig(frist, frist));
        assertEquals(0, Ausleihregeln.tageUeberfaellig(frist, frist.minusDays(3)));
        assertEquals(1, Ausleihregeln.tageUeberfaellig(frist, frist.plusDays(1)));
    }

    @Test
    void grenzenBeimAusleihen() {
        assertDoesNotThrow(() -> Ausleihregeln.pruefeAusleihe(1, 4, false));
        assertThrows(BibliothekException.class, () -> Ausleihregeln.pruefeAusleihe(0, 0, false));
        assertThrows(BibliothekException.class, () -> Ausleihregeln.pruefeAusleihe(1, 5, false));
        assertThrows(BibliothekException.class, () -> Ausleihregeln.pruefeAusleihe(1, 0, true));
    }
}
