package bibliothek;

/** Ein fachlicher Fehler, den man dem Benutzer direkt zeigen kann. */
public class BibliothekException extends RuntimeException {
    public BibliothekException(String meldung) {
        super(meldung);
    }
}
