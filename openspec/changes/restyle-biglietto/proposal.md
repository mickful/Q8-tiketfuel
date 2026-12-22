# Proposal

## Why

L'app usa il tema Material di default: funziona, ma non ha identità e l'elenco dei buoni è una lista di righe uniformi. Un mockup approvato dall'utente ("Biglietto in Salvia") propone uno stile pulito ed elegante in cui ogni buono è un biglietto con matrice e perforazione, e l'elenco si può filtrare per stato. Il wallet e l'OCR sono stabili (`voucher-wallet`, `voucher-ocr`), quindi è il momento di dare all'app un tema coerente prima di aggiungere lo storico utilizzi (`add-voucher-history`), che si appoggerà al nuovo dettaglio.

## What Changes

- **Tema**: palette (fondo, superfici, testi, accento salvia, colori di stato), tipografia con il font Plus Jakarta Sans (licenza OFL) incluso nell'app, forme e spaziature, applicati a tutte le schermate, in versione chiara e scura (palette "Salvia scura"); il tema segue l'impostazione di sistema.
- **Elenco**: titolo "Disponibili" con il totale utilizzabile in evidenza, pulsante tondo "+" che apre il menu esistente (a mano, foto, immagine, PDF), e un nuovo comportamento: **filtri a pillola** Tutti / In scadenza / Esauriti. Ogni buono è un "biglietto" con matrice colorata per stato a sinistra, perforazione tratteggiata e dati a destra.
- **Dettaglio**: card unica con parte alta in colore accento (taglio, stato, residuo in grande, scadenza), perforazione, griglia dei dati (PIN mascherato, valore, S/N, acquisto) e pulsanti a pillola per mostrare il codice e aggiornare il residuo da ricevuta, oltre all'aggiornamento manuale esistente. Il layout lascia un punto di estensione per la sezione "Utilizzi" di `add-voucher-history`, che non fa parte di questa change.
- **Altre schermate** (form, acquisizione, revisione, ricevuta, codice): ereditano tema, colori e font; layout invariato salvo adattamenti minimi. La schermata del codice resta chiara e ad alto contrasto anche in modalità scura.
- Nessun cambiamento a dati, database, OCR, regole di stato o calcolo del totale.

## Capabilities

### New Capabilities
- `app-theme`: identità visiva dell'app: palette chiara e scura con relativi contrasti minimi, scelta del tema in base al sistema, font incluso nell'app senza download, requisiti di accessibilità (target, descrizioni, ridimensionamento del testo), schermata del codice sempre chiara e ad alto contrasto.

### Modified Capabilities
- `voucher-wallet`: il requisito "Elenco dei buoni" aggiunge i filtri per stato; ordine e contenuto delle righe restano.

## Impact

- Codice: nuovo package `ui/theme` (colori, tipografia, forme, `TiketfuelTheme`), nuovi composable condivisi (biglietto, perforazione, pillole), riscrittura di `VoucherListScreen` e `VoucherDetailScreen`, stato di filtro in `VoucherListViewModel`; `MainActivity` usa `TiketfuelTheme` invece di `MaterialTheme`; `Formatting.kt` (colori di stato) passa al tema.
- Risorse: font Plus Jakarta Sans nei pesi 400/500/600/700/800 in `res/font`, con il testo della licenza OFL; nuove stringhe in `strings.xml`.
- Dimensione APK: alcune centinaia di KB per i font.
- Test: ViewModel dell'elenco (filtri), funzione pura di contrasto WCAG che verifica entrambe le palette, verifica manuale su telefono in modalità chiara e scura. Nessuna dipendenza nuova.
