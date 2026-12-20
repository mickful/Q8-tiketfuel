# Proposal

## Why

L'app oggi mostra solo una schermata segnaposto. Il valore minimo per l'utente è avere i propri buoni Q8 Ticketfuel in un unico posto, con residuo e scadenza sempre visibili e il PIN pronto da digitare alla colonnina, senza cercare lo scontrino del supermercato. È la base su cui poggeranno l'importazione dal PDF, la lettura dello scontrino della pompa e i promemoria. Non dipende da campioni reali né da servizi esterni, quindi può partire subito.

## What Changes

- Elenco dei buoni ordinato per scadenza, con PIN mascherato, residuo, valore, stato (attivo, in scadenza, scaduto, esaurito) e totale del credito utilizzabile.
- Inserimento manuale di un buono: PIN di esattamente 12 cifre, valore nominale e scadenza obbligatori; numero di serie (S/N) e data d'acquisto facoltativi; rifiuto dei PIN già presenti.
- Dettaglio del buono con PIN mascherato e visualizzazione su richiesta di PIN in chiaro e barcode Code 128 (marcato sperimentale finché non è provato alla colonnina), con schermo sempre acceso e screenshot bloccati.
- Aggiornamento manuale del residuo, modifica ed eliminazione con conferma.
- Protezione del PIN: mai nei log, nessun backup automatico, dati solo sul dispositivo.
- Modello dati esteso con numero di serie e data d'acquisto. Lo schema viene riscritto restando alla versione 1, senza migrazione: nella versione 0.1.0 il database non è mai stato creato.

## Capabilities

### New Capabilities
- `voucher-wallet`: archivio locale dei buoni carburante, loro stato e credito, inserimento e gestione manuale, visualizzazione protetta del PIN e del barcode.

### Modified Capabilities

Nessuna.

## Impact

- **Codice:** nuove schermate Compose (elenco, inserimento/modifica, dettaglio, codice), ViewModel, repository; `Voucher`, `VoucherDao` e `TiketfuelDatabase` estesi; `MainActivity` diventa l'host della navigazione; `HomeScreen` segnaposto rimossa.
- **Dipendenze:** Navigation Compose. `zxing-core` e Room sono già presenti.
- **Database:** schema riscritto restando alla versione 1; `app/schemas/.../1.json` rigenerato. Le migrazioni serviranno dalla prima versione che salva davvero dei buoni.
- **Manifest:** `allowBackup` resta `false`, con regole che escludono il backup automatico su Drive e consentono il trasferimento diretto tra telefoni; nessun nuovo permesso.
- **Dati reali:** nessuno nel repository; test e anteprime usano PIN inventati.
- **Fuori ambito:** importazione dal PDF, lettura dello scontrino della pompa, promemoria, login Google, sblocco biometrico, cambio di package e nome dell'app, backup su file cifrato con password (salvabile anche su Drive, a scelta dell'utente), previsto in una change dedicata `add-voucher-backup`.
