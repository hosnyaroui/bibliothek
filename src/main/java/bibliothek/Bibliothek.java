package bibliothek;

import java.sql.Connection;
import java.sql.Date;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Statement;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;

/** Alle Zugriffe auf die Datenbank. */
public class Bibliothek {
    private final Connection db;

    public Bibliothek(Connection db) {
        this.db = db;
    }

    public int neuesBuch(String titel, String autor, int exemplare) throws SQLException {
        if (titel.isBlank() || autor.isBlank()) throw new BibliothekException("Titel und Autor sind Pflicht");
        if (exemplare < 1) throw new BibliothekException("Mindestens ein Exemplar");
        return einfuegen("INSERT INTO buch (titel, autor, exemplare) VALUES (?, ?, ?)", titel, autor, exemplare);
    }

    public int neuesMitglied(String name) throws SQLException {
        if (name.isBlank()) throw new BibliothekException("Name ist Pflicht");
        return einfuegen("INSERT INTO mitglied (name) VALUES (?)", name);
    }

    public List<Buch> suche(String text) throws SQLException {
        String sql = """
            SELECT b.id, b.titel, b.autor, b.exemplare,
                   b.exemplare - COUNT(a.id) AS verfuegbar
            FROM buch b
            LEFT JOIN ausleihe a ON a.buch_id = b.id AND a.zurueck_am IS NULL
            WHERE b.titel LIKE ? OR b.autor LIKE ?
            GROUP BY b.id
            ORDER BY b.titel
            """;
        try (PreparedStatement ps = vorbereiten(sql, "%" + text + "%", "%" + text + "%");
             ResultSet rs = ps.executeQuery()) {
            List<Buch> treffer = new ArrayList<>();
            while (rs.next()) {
                treffer.add(new Buch(rs.getInt("id"), rs.getString("titel"), rs.getString("autor"),
                        rs.getInt("exemplare"), rs.getInt("verfuegbar")));
            }
            return treffer;
        }
    }

    /**
     * Prüfen und Speichern passieren in einer Transaktion. FOR UPDATE sperrt das Buch und das Mitglied,
     * damit zwei Personen nicht gleichzeitig das letzte Exemplar bekommen.
     */
    public LocalDate ausleihen(int buchId, int mitgliedId, LocalDate heute) throws SQLException {
        db.setAutoCommit(false);
        try {
            int exemplare = zahl("SELECT exemplare FROM buch WHERE id = ? FOR UPDATE", "Buch nicht gefunden", buchId);
            zahl("SELECT id FROM mitglied WHERE id = ? FOR UPDATE", "Mitglied nicht gefunden", mitgliedId);
            int verliehen = zahl("SELECT COUNT(*) FROM ausleihe WHERE buch_id = ? AND zurueck_am IS NULL", "", buchId);
            int offen = zahl("SELECT COUNT(*) FROM ausleihe WHERE mitglied_id = ? AND zurueck_am IS NULL", "", mitgliedId);
            int zuSpaet = zahl("SELECT COUNT(*) FROM ausleihe WHERE mitglied_id = ? AND zurueck_am IS NULL AND faellig_am < ?",
                    "", mitgliedId, Date.valueOf(heute));

            Ausleihregeln.pruefeAusleihe(exemplare - verliehen, offen, zuSpaet > 0);

            LocalDate faellig = Ausleihregeln.faelligAm(heute);
            einfuegen("INSERT INTO ausleihe (buch_id, mitglied_id, faellig_am) VALUES (?, ?, ?)",
                    buchId, mitgliedId, Date.valueOf(faellig));
            db.commit();
            return faellig;
        } catch (SQLException | RuntimeException fehler) {
            db.rollback();
            throw fehler;
        } finally {
            db.setAutoCommit(true);
        }
    }

    public void zurueckgeben(int buchId, int mitgliedId, LocalDate heute) throws SQLException {
        String sql = """
            UPDATE ausleihe SET zurueck_am = ?
            WHERE buch_id = ? AND mitglied_id = ? AND zurueck_am IS NULL
            ORDER BY faellig_am LIMIT 1
            """;
        try (PreparedStatement ps = vorbereiten(sql, Date.valueOf(heute), buchId, mitgliedId)) {
            if (ps.executeUpdate() == 0) throw new BibliothekException("Keine offene Ausleihe gefunden");
        }
    }

    public List<Ueberfaellig> ueberfaellige(LocalDate heute) throws SQLException {
        String sql = """
            SELECT a.id, b.titel, m.name, a.faellig_am
            FROM ausleihe a
            JOIN buch b ON b.id = a.buch_id
            JOIN mitglied m ON m.id = a.mitglied_id
            WHERE a.zurueck_am IS NULL AND a.faellig_am < ?
            ORDER BY a.faellig_am
            """;
        try (PreparedStatement ps = vorbereiten(sql, Date.valueOf(heute)); ResultSet rs = ps.executeQuery()) {
            List<Ueberfaellig> liste = new ArrayList<>();
            while (rs.next()) {
                LocalDate faellig = rs.getDate("faellig_am").toLocalDate();
                liste.add(new Ueberfaellig(rs.getInt("id"), rs.getString("titel"), rs.getString("name"),
                        faellig, Ausleihregeln.tageUeberfaellig(faellig, heute)));
            }
            return liste;
        }
    }

    private PreparedStatement vorbereiten(String sql, Object... werte) throws SQLException {
        PreparedStatement ps = db.prepareStatement(sql, Statement.RETURN_GENERATED_KEYS);
        for (int i = 0; i < werte.length; i++) ps.setObject(i + 1, werte[i]);
        return ps;
    }

    private int einfuegen(String sql, Object... werte) throws SQLException {
        try (PreparedStatement ps = vorbereiten(sql, werte)) {
            ps.executeUpdate();
            try (ResultSet rs = ps.getGeneratedKeys()) {
                rs.next();
                return rs.getInt(1);
            }
        }
    }

    private int zahl(String sql, String wennLeer, Object... werte) throws SQLException {
        try (PreparedStatement ps = vorbereiten(sql, werte); ResultSet rs = ps.executeQuery()) {
            if (!rs.next()) throw new BibliothekException(wennLeer);
            return rs.getInt(1);
        }
    }
}
