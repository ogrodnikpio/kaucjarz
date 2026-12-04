package pl.kaucjarz.rozliczenie;

/** Wiersz listy „Rozliczenia kurierów” (US-ADM-04 KA3): ile kurier ma oddać firmie. */
public record DlugKuriera(Long kurierId, String imie, String email, long kwotaGroszy) { }
