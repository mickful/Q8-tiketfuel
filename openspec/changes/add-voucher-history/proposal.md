# Proposal

## Why

Oggi il dettaglio di un buono mostra solo il residuo attuale: non si vede come ci si è arrivati (quando è stato aggiunto, quanti rifornimenti, quali correzioni a mano). Il mockup approvato "Biglietto in Salvia" prevede sotto la card una sezione "Utilizzi", lasciata come punto di estensione dalla change `restyle-biglietto`. Lo storico aiuta a controllare il credito e a riconoscere errori di lettura della ricevuta.

## What Changes

- **Storico dei movimenti** per ogni buono, salvato in locale in una nuova tabella Room. Tipi di movimento: aggiunta del buono (valore iniziale), residuo da ricevuta (differenza), residuo modificato a mano (differenza), modifica dei dati (valore e/o scadenza). Il PIN e le informazioni derivate dal PIN MUST NOT essere registrati nello storico.
- **Sezione "Utilizzi"** nel dettaglio, sotto la card: righe con data, etichetta ("Aggiunto", "Da ricevuta", "A mano", "Modificato") e importo con segno (es. "21 dic · Da ricevuta  −35,01 €").
- **Database**: schema Room da 1 a 2 con una `Migration` reale, non distruttiva e testata. I buoni già presenti restano invariati e non ricevono uno storico ricostruito.
- **Coerenza**: il movimento è scritto nella stessa transazione dell'aggiornamento del buono; eliminando un buono si elimina anche il suo storico (foreign key `ON DELETE CASCADE`).
- Nessun log, nessun invio in rete; i backup restano esclusi.

## Capabilities

### New Capabilities
- `voucher-history`: registrazione dei movimenti di un buono (tipi, date, importi, esclusione del PIN), coerenza transazionale con il buono, eliminazione a cascata, visualizzazione nella sezione "Utilizzi" del dettaglio, migrazione del database senza perdita di dati.

### Modified Capabilities
- `voucher-wallet`: "Aggiornamento del residuo", "Modifica di un buono" ed "Eliminazione con conferma" aggiungono la registrazione o la rimozione dello storico.

## Impact

- Codice: nuova entity `VoucherMovement` e `VoucherMovementDao` in `data/db`, `TiketfuelDatabase` alla versione 2 con `MIGRATION_1_2`, `VoucherRepository` con operazioni transazionali (`withTransaction`) e flusso dei movimenti; `VoucherDetailViewModel`/`VoucherDetailScreen` con la sezione "Utilizzi"; `ReceiptViewModel`, `VoucherFormViewModel` e `ScanViewModel` indicano l'origine del cambiamento; `FakeVoucherRepository` nei test.
- Schema: nuovo `app/schemas/.../2.json` da committare; `1.json` resta come base del test di migrazione.
- Test: migrazione 1→2 con `MigrationTestHelper` su Robolectric (dipendenza di test `room-testing`, stessa versione di Room), repository e ViewModel su JVM.
- Documentazione: `CLAUDE.md` (schema 2, storico).
