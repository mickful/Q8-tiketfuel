# Design

## Context

- Esistono già l'entità Room `Voucher` (`code` univoco, `initialValueCents`, `remainingCents`, `expiresAtMillis`, `createdAtMillis`), `VoucherDao` e `TiketfuelDatabase` alla versione 1 con schema esportato in `app/schemas/`. `TiketfuelApplication` crea il database in modo pigro; `MainActivity` mostra una `HomeScreen` segnaposto.
- Nessuna libreria di navigazione né ViewModel in uso. Dipendenze già presenti: Compose (BOM), Material 3, lifecycle-viewmodel-compose, Room, `zxing-core`.
- La CI esegue solo `lintDebug testDebugUnitTest assembleDebug`: i test strumentati non girano. minSdk 26, quindi `java.time` è disponibile senza desugaring.
- Nella versione 0.1.0 il database non è mai stato creato: `TiketfuelApplication.database` è pigro e nessuna schermata lo usa, quindi nessun dispositivo ha un file di database.
- Vincolo dell'utente: i dati reali dei buoni non vanno mai online, né nel repository pubblico. Test e anteprime usano solo PIN inventati.

## Goals / Non-Goals

**Goals:**
- Logica di dominio (formato del PIN, importi, stato, ordinamento, totale) in Kotlin puro, testabile con unit test JVM e indipendente da Android.
- Database verificato nella CI, non solo a mano.
- Protezione del PIN applicata in modo strutturale (il tipo stesso non si lascia stampare), non affidata alla disciplina di chi scrive codice.

**Non-Goals:**
- Dependency injection con framework (Hilt, Koin): un contenitore manuale basta per pochi oggetti.
- Test strumentati e test UI Compose sul dispositivo: le parti di sola interfaccia si verificano a mano con una checklist.
- Luminosità massima dello schermo sul codice, sblocco biometrico, tema grafico curato.

## Decisions

### 1. Scadenza e acquisto come date, non istanti
`expiresAtMillis` diventa `expiresOn: LocalDate`, salvato come giorno epoch (`Long`) tramite un `TypeConverter`. Lo stesso per il nuovo `purchasedOn: LocalDate?`. Il buono ha una data di scadenza "di calendario" valida per tutto il giorno: con un istante in millisecondi il confronto dipenderebbe dal fuso orario e dall'ora di inserimento.

Alternativa scartata: tenere i millisecondi alla mezzanotte UTC. Funziona, ma costringe ogni confronto a ricordarsi la conversione, e l'errore si vede solo vicino alla mezzanotte.

### 2. Schema riscritto alla versione 1, senza migrazione
Il database non è mai stato creato su nessun dispositivo (vedi Context), quindi lo schema nuovo diventa direttamente la versione 1: si modifica l'entità e si rigenera `app/schemas/.../1.json`. Non servono codice né test di migrazione.

Alternative scartate:
- versione 2 con `Migration(1, 2)`: codice e test per dati che non esistono;
- versione 2 con `fallbackToDestructiveMigrationFrom(1)`: inutile senza file v1, e introdurrebbe un meccanismo distruttivo nel codice.

Da qui in avanti lo schema 1 è definitivo: la prima versione che salva buoni reali lo fissa, e ogni cambiamento successivo richiede una migrazione vera, mai distruttiva, perché i dati valgono denaro.

### 3. Dominio puro separato da Room
Package `domain`:
- `VoucherPin`: normalizza l'input (toglie spazi e trattini), valida 12 cifre, formatta `1234 5678 9012`, maschera `•••• •••• 9012`. Il suo `toString()` restituisce la forma mascherata.
- `Money`: centesimi `Long`; parsing e formattazione in italiano (`32,40`), sempre con due decimali.
- `VoucherStatus` e `statusOf(voucher, today)`: ordine esaurito → scaduto → in scadenza (≤ 30 giorni) → attivo. `today` è un parametro, mai letto dentro la funzione, così i test fissano la data.
- Ordinamento dell'elenco e totale del credito utilizzabile come funzioni pure.

Anche `Voucher` (entità) sovrascrive `toString()` mascherando il PIN: se qualcuno in futuro registra un oggetto `Voucher` nei log, il PIN non esce comunque.

### 4. Architettura dell'interfaccia
- Una sola Activity con Navigation Compose e rotte testuali: `list`, `add`, `edit/{id}`, `detail/{id}`, `code/{id}`. Le rotte testuali evitano di introdurre il plugin di serializzazione Kotlin per la navigazione tipizzata.
- Un ViewModel per schermata (`VoucherListViewModel`, `VoucherFormViewModel` per inserimento e modifica, `VoucherDetailViewModel`), creati con `viewModelFactory { initializer { ... } }` a partire da un `AppContainer` manuale in `TiketfuelApplication`, che espone il `VoucherRepository`.
- `VoucherRepository` sopra il DAO: espone `Flow` per elenco e dettaglio, e operazioni di inserimento, modifica, aggiornamento del residuo ed eliminazione. Per i PIN duplicati controlla prima con `findByCode` e intercetta comunque il vincolo univoco di SQLite, restituendo un risultato `Duplicate` invece di un'eccezione.
- Il form valida con le funzioni di dominio e mostra l'errore sul campo; il salvataggio è possibile solo con tutti i campi validi.
- Lo stato dei buoni si ricalcola con la data di oggi a ogni emissione del database e alla ripresa dell'app, così un buono scade senza dover modificare i dati.
- Testi dell'interfaccia in `strings.xml`, solo in italiano.

### 5. Schermata del codice come destinazione separata
Il PIN in chiaro vive solo nella destinazione `code/{id}`. Uscendo, la destinazione viene distrutta e nulla resta in memoria nello stato del dettaglio: il ritorno al PIN mascherato è garantito dalla struttura. Con un `DisposableEffect` la schermata:
- aggiunge `FLAG_SECURE` alla finestra, che blocca screenshot, registrazione e anteprima nelle recenti, e lo toglie all'uscita;
- imposta `keepScreenOn` sulla vista, e lo toglie all'uscita.

Alternativa scartata: un interruttore "mostra/nascondi" dentro il dettaglio. Richiederebbe di attivare e disattivare `FLAG_SECURE` dentro la stessa schermata e rischierebbe di lasciare il PIN visibile dopo una rotazione o il ritorno dalle recenti.

### 6. Barcode con `zxing-core`
`Code128Writer` produce una `BitMatrix` dalle 12 cifre; zxing sceglie da solo il set C, il più compatto per le sole cifre. La matrice diventa una `ImageBitmap` nera su bianco, con zona di rispetto, larga quanto lo schermo. Nessuna libreria in più: `zxing-core` è già nelle dipendenze e contiene anche il lettore usato nei test.

### 7. Backup: niente cloud, sì al trasferimento diretto
`allowBackup="false"` resta, ma da Android 12 non basta a escludere il trasferimento da telefono a telefono. Si aggiungono `dataExtractionRules`:
- `<cloud-backup>` esclude tutto, quindi niente backup su Google Drive;
- `<device-transfer>` resta consentito: il trasferimento diretto tra telefoni, via cavo o rete locale, non passa da Internet e permette di portarsi i buoni su un telefono nuovo.

Così si toglie anche l'avviso di lint sulla mancanza delle regole.

Il backup scelto dall'utente arriverà con la change dedicata `add-voucher-backup`: esportazione su file cifrato con una password dell'utente, salvato dove l'utente sceglie tramite il selettore di file di Android (memoria del telefono, PC, oppure Google Drive se installato), e importazione dallo stesso file. Così Drive resta facoltativo, l'app non ha bisogno né del login né delle API di Drive, e Google non può leggere il contenuto. Il backup automatico di Android su Drive resta escluso anche dopo.

### 8. Test nella CI
- **Dominio:** unit test JVM puri per PIN, importi, stato (compresi l'ultimo giorno di validità e la precedenza di "esaurito"), ordinamento e totale.
- **Database:** Robolectric, così DAO, vincolo univoco e `TypeConverter` girano dentro `testDebugUnitTest`.
- **ViewModel:** test JVM con un repository finto e `kotlinx-coroutines-test`.
- **Barcode:** prova di andata e ritorno: codifica con `Code128Writer` e decodifica con `Code128Reader` dalla stessa matrice, controllando che il risultato sia uguale al PIN.
- **Solo interfaccia** (`FLAG_SECURE`, schermo acceso, aspetto, lettura del barcode con un'app scanner): checklist manuale sul dispositivo nelle task.

Nuove dipendenze di test: Robolectric, `androidx.test:core`, `kotlinx-coroutines-test`. Nuova dipendenza dell'app: Navigation Compose. Le versioni si scelgono compatibili con AGP 8.7.3, Kotlin 2.0.21 e la BOM Compose attuale, senza aggiornare il resto del catalogo, che è una change a parte.

## Risks / Trade-offs

- [Robolectric con Room potrebbe non funzionare con le versioni del catalogo] → Prova all'inizio dell'implementazione, come prima task. Se non funziona, i test del database diventano test strumentati, eseguiti a mano e documentati, e la CI copre solo dominio e ViewModel.
- [Il primo avvio di Robolectric scarica il jar di Android da Maven e rallenta la prima build della CI] → `setup-gradle` mette in cache le dipendenze dalle esecuzioni successive.
- [Il DatePicker di Material 3 è un'API sperimentale] → Accettato con l'annotazione di opt-in. È l'unica API di questo tipo e si può sostituire senza toccare il dominio.
- [Il barcode potrebbe non essere letto dalle colonnine] → È dichiarato sperimentale nell'interfaccia e il PIN digitato funziona sempre. La prova sul campo dirà se tenerlo.
- [Lo stato dipende dalla data del telefono] → Accettato: il telefono è la fonte di verità per l'utente. Il ricalcolo alla ripresa evita stati vecchi a cavallo della mezzanotte.
- [Finché non arriva `add-voucher-backup`, un telefono senza trasferimento diretto perde i buoni al cambio di dispositivo] → Accettato: la change del backup cifrato è la prossima candidata dopo questa.
- [Un dispositivo di sviluppo che avesse già creato il database con uno schema intermedio andrebbe in errore all'apertura] → Durante lo sviluppo si disinstalla l'app prima di provare uno schema cambiato; non riguarda gli utenti.

## Migration Plan

Nessuna migrazione: lo schema riscritto resta alla versione 1 e `1.json` viene rigenerato dalla build e versionato. In caso di problemi si annulla la PR.
