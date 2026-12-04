package pl.kaucjarz.konto;

/**
 * Role w systemie (sekcja 4 wymagań).
 * KLIENT zakłada konto sam (US-B2C-01), KURIER i ADMIN powstają tylko z seeda (Z-7).
 */
public enum Rola {
    KLIENT,
    KURIER,
    ADMIN
}
