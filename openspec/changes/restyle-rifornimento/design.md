# Design

## Context

Riferimento visivo: mockup "J2 · Rifornimento" sul canvas di progetto (Home, Codice, Residuo, Aggiungi, Consumo mensile, Buono). Il consumo mensile resta fuori da questa change. Il tema attuale (`ui/theme`, Biglietto in Salvia) ha già `contrastRatio`, `StatusColors` e `amountStyle`: si riusano.

## Goals / Non-Goals

**Goals**
- Home orientata all'azione: buono suggerito e codice in un tocco.
- Colore d'accento e modalità scura scelti dall'utente, persistenti.
- Nessuna emoji né icona a colori: solo icone a tratto che seguono il colore del testo.
- Messaggi che cambiano a ogni apertura, senza rete e senza PIN.

**Non-Goals**
- "L'ho esaurito", consumo mensile, colore libero, colori dinamici di sistema (Material You).
- Animazioni continue dei messaggi.

## Decisions

### Palette per accento
Ogni accento definisce `accent` (sfondo della home e delle schermate di scelta, pulsante su card nera) e `onAccent` (testo su accento, sempre quasi nero `#111111`). Colori fissi: `ink #111111` (card e pulsanti principali), `panel #FFFFFF`, `muted #6B675E` (era #77736A: scurito per avere margine sul 4,5:1), `line #EEEBE3`.

| Accento | Chiaro (sfondo) | Scuro (accento su `#121212`) |
|---|---|---|
| Giallo (predefinito) | `#FFD23F` | `#FFD23F` |
| Salvia | `#B9D3C2` | `#9CC5AE` |
| Azzurro | `#B8D4F0` | `#8FBCEB` |
| Corallo | `#FFB4A2` | `#FF9C85` |
| Lilla | `#D3C4F0` | `#B9A3EB` |

In scuro lo sfondo è `#121212`, i pannelli `#1E1E1E`, il testo `#F2F0EA`; l'accento colora la card del buono suggerito e i pulsanti principali (testo `#111111`). I valori sono un punto di partenza: il test di contrasto li fa fallire se una coppia scende sotto 4,5:1, e in quel caso si scuriscono o schiariscono.

Alternativa scartata: colore libero, perché il contrasto non sarebbe garantito.

### Impostazioni con DataStore Preferences
Due chiavi: `accent` (nome dell'enum) e `dark_mode` (`SYSTEM`/`LIGHT`/`DARK`). Un `SettingsRepository` espone un `Flow<AppSettings>`; `MainActivity` lo osserva e passa i valori a `TiketfuelTheme`. Valore sconosciuto o assente → predefinito. Room sarebbe sproporzionato per due valori; `SharedPreferences` non è osservabile in modo pulito.

### Buono suggerito
`suggestedVoucher(vouchers, today)` in `domain`: tra i buoni utilizzabili (stato attivo o in scadenza, residuo > 0) quello con scadenza più vicina; a parità, quello con residuo minore (per consumarlo prima); poi l'id più basso. Nessuno utilizzabile → la card è sostituita da un invito ad aggiungere un buono.

### Messaggi della home
`homeMessages(vouchers, today)` restituisce i messaggi possibili come dati (tipo + numeri), non testo: le stringhe sono in `strings.xml` con plurali. Messaggi sui dati: buoni in scadenza entro 30 giorni ("Un buono scade tra N giorni") e nessun buono utilizzabile; niente totale, che la home mostra già in alto. Più frasi leggere fisse. La home ne sceglie uno a ogni apertura (nuova istanza del ViewModel o ritorno in primo piano) evitando di ripetere l'ultimo mostrato; il cambio usa una dissolvenza breve. I messaggi non contengono PIN né parti del PIN.

### Icone
Le icone Lucide usate (camera, image, file-text, pencil, plus, x, chevron, more-horizontal, barcode, fuel, receipt, settings, history, ticket, check) sono copiate come `ImageVector` in `ui/icons/Lucide.kt` con tratto 2 e colore `LocalContentColor`. Niente libreria esterna. Licenza ISC in `assets/licenses/Lucide-LICENSE.txt`.

### Navigazione
`list` diventa `home`. Nuove rotte: `settings`, `remaining/{id}` (scelta da ricevuta / a mano), `add/choose` (foto, immagine, PDF, a mano). Le rotte di destinazione (`scan?source=`, `add`, form di aggiornamento manuale) restano.

## Risks / Trade-offs

- [Accento chiaro come sfondo dà poco contrasto al testo secondario] → il testo secondario sull'accento usa `#111111` con opacità controllata dal test, non grigio fisso.
- [Cambio di font e icone su tutte le schermate] → verifica manuale con testo a 1,3× su ogni schermata.
- [DataStore è una dipendenza nuova] → libreria AndroidX stabile, nessun permesso.

## Migration Plan

Nessuna migrazione di dati. Al primo avvio dopo l'aggiornamento non ci sono impostazioni salvate: Giallo e Sistema.

## Open Questions

- Nessuna aperta: font Sora e filtri nel pannello "Tutti i buoni" sono da confermare in revisione.
