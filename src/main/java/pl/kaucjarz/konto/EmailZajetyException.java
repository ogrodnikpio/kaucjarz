package pl.kaucjarz.konto;

/** Rzucany, gdy konto z danym e-mailem już istnieje (US-B2C-01 KA2). */
public class EmailZajetyException extends RuntimeException {

    public EmailZajetyException(String email) {
        super("Konto z tym adresem już istnieje: " + email);
    }
}
