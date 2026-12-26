# Design

## Context

`SecureWindow` era usato solo da `VoucherCodeScreen` e `ScanReviewScreen`; `VoucherFormScreen` mostra il PIN senza protezione. Il manifest dell'app chiede `INTERNET` e `POST_NOTIFICATIONS`; `transport-backend-cct` e `transport-runtime` (datatransport, telemetria di ML Kit) aggiungono `INTERNET` e `ACCESS_NETWORK_STATE`. `play-services-auth` non è usata dal codice.

## Goals / Non-Goals

**Goals:** nessuna schermata con il PIN in chiaro senza protezione; PIN in modifica solo su richiesta; app senza accesso alla rete.

**Non-Goals:** blocco dell'app (PIN/biometria), cifratura del database, gestione degli appunti, accesso Google e promemoria.

## Decisions

### D1. PIN in modifica: stato nel ViewModel, testo mascherato nel campo
`pinVisible` (falso all'apertura, mai persistito, non in `SavedStateHandle`) e, da questo, `pinHidden`/`pinFieldText`. Da nascosto il campo riceve la **stringa mascherata** (`VoucherPin.maskPin`), non il PIN con una `VisualTransformation`: così le cifre non raggiungono la semantica, quindi nemmeno TalkBack. Il campo è in sola lettura e `onPinChange` è ignorato, quindi il testo mascherato non può diventare il PIN; il salvataggio usa sempre il PIN tenuto nello stato. Un errore sul PIN (formato o duplicato) imposta `pinVisible`. In aggiunta nulla cambia. Il comando è un pulsante di testo "Mostra"/"Nascondi" in coda al campo.

### D2. `SecureWindow` con conteggio per finestra
In `TiketfuelNavHost` le schermate si scambiano con la dissolvenza di Navigation Compose: la schermata che entra è composta prima che quella uscente sia eliminata. Due schermate protette possono susseguirsi (per esempio tornando da "Modifica" o dal codice e riaprendoli subito, mentre la vecchia sta ancora uscendo): l'uscita della vecchia toglierebbe `FLAG_SECURE` appena messo dalla nuova. Ogni composizione ora acquisisce e rilascia un conteggio per `Window` (e per `View` per lo schermo acceso); il flag si toglie solo a zero. Tutto sul thread principale.

### D3. Permessi di rete rimossi con `tools:node="remove"`
Si rimuovono sia `INTERNET` sia `ACCESS_NETWORK_STATE`. Il rischio di togliere il secondo è stato controllato sul bytecode di `transport-runtime` 2.2.6 e `transport-backend-cct` 2.3.3:

- chi richiede il permesso è `CctTransportBackend.decorate` e `Uploader.isNetworkAvailable` (`getActiveNetworkInfo`) e `JobScheduler.schedule` con vincolo di rete;
- tutti sono raggiunti solo attraverso `Executor.execute` dell'esecutore di datatransport, un `SafeLoggingExecutor` che cattura `Exception` e quindi la `SecurityException`, registrandola nel log; `decorate` è il primo passo, quindi l'evento di telemetria non viene nemmeno salvato;
- nelle classi di ML Kit e Google Play services incluse non ci sono chiamate a `ConnectivityManager`.

Il riconoscimento del testo (modello incluso nell'APK) non passa da quel codice. Alternativa scartata: lasciare `ACCESS_NETWORK_STATE`, che da solo non permette di trasmettere nulla ma non serve. La verifica è statica: la prova dell'OCR sull'emulatore resta nei task; se emergesse un problema, si ripristina solo `ACCESS_NETWORK_STATE`.

### D4. Test del manifest unito
Robolectric legge il manifest unito della variante debug: il test controlla i permessi richiesti, con un controllo positivo sul permesso interno di `androidx.core`. L'APK release si controlla con `aapt dump permissions`.

## Risks / Trade-offs

- [Un aggiornamento di ML Kit potrebbe chiamare la rete sul thread del chiamante] → da ricontrollare quando si aggiornano le librerie.
- [Avvisi di datatransport nel logcat] → innocui; non contengono dati dei buoni.
- [Modificare il PIN richiede un tocco in più] → è un'operazione rara.

## Migration Plan

Nessuna migrazione di dati. Rilascio come hotfix 0.3.1; l'aggiornamento sopra la 0.3.0 conserva l'archivio.
