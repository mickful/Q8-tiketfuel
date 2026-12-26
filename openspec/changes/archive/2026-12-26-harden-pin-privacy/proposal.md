# Proposal

## Why

Un'analisi di sicurezza ha trovato che il modulo di un buono ("Aggiungi" e "Modifica") mostra il PIN intero senza alcuna protezione: screenshot, registrazione dello schermo e anteprima nelle app recenti lo catturano, e in modifica compare senza che l'utente lo abbia chiesto. Inoltre l'app, che per scelta funziona solo sul telefono, ha il permesso di rete (dichiarato nel suo manifest e dalla telemetria delle librerie di ML Kit) e dipendenze e permessi per funzioni non ancora esistenti. Il PIN è denaro spendibile: la correzione esce come hotfix 0.3.1.

## What Changes

- **Modulo del buono protetto**: screenshot, registrazione e anteprima nelle app recenti bloccati in aggiunta e in modifica.
- **PIN mascherato in modifica**: all'apertura si vedono solo le ultime quattro cifre e il campo non è modificabile; "Mostra" lo rende visibile e modificabile, "Nascondi" lo maschera di nuovo. Salvando senza mostrarlo il PIN resta invariato; un errore sul PIN lo rende visibile. In aggiunta il campo resta come oggi.
- **Protezione dello schermo robusta**: resta attiva finché almeno una schermata che la richiede è composta (le dissolvenze di navigazione sovrappongono due schermate).
- **Niente rete**: `INTERNET` e `ACCESS_NETWORK_STATE` rimossi dal manifest unito, anche se dichiarati dalle librerie.
- **Pulizia**: tolti il permesso `POST_NOTIFICATIONS` e la dipendenza `play-services-auth`, inutilizzati; torneranno con i promemoria.

## Capabilities

### New Capabilities
<!-- nessuna -->

### Modified Capabilities
- `voucher-wallet`: PIN in chiaro su richiesta (modulo del buono), PIN mascherato in modifica, protezione dello schermo estesa al modulo, nessun accesso alla rete.

## Impact

- Codice: `VoucherFormScreen`/`VoucherFormViewModel` (`pinVisible`), `SecureWindow` (conteggio per finestra), `AndroidManifest.xml`, `app/build.gradle.kts`, `gradle/libs.versions.toml`, `strings.xml`.
- Telemetria di ML Kit: non può più essere inviata; il riconoscimento del testo è sul dispositivo e non cambia.
- Database: nessuna modifica.
- Versione: `VERSION_NAME=0.3.1` (hotfix).
- Test: ViewModel del modulo, permessi del manifest unito, conteggio della protezione.
