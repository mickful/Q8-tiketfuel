# Design

## Context

- Motivazione e perimetro in `proposal.md`; requisiti in `specs/voucher-ocr/spec.md` e nel delta di `specs/voucher-wallet/spec.md`.
- Esistono già dominio puro (`VoucherPin`, `Money`, `VoucherRules`), `VoucherRepository` con `SaveResult` (`Saved`, `Duplicate`, `NotFound`), `AppContainer` manuale, Navigation Compose con route testuali (`list`, `add`, `edit/{id}`, `detail/{id}`, `code/{id}`).
- La CI esegue solo test JVM (Robolectric incluso): nessun test strumentato. ML Kit e `PdfRenderer` non girano sulla JVM in modo affidabile.
- Nessun esempio reale di buono, scontrino o ricevuta è disponibile, né può entrare nel repository: il formato del testo è ipotizzato.
- Schema Room 1 definitivo: questa change non modifica il database.

## Goals / Non-Goals

**Goals:**
- Estrazione dei campi (parsing) in Kotlin puro nel package `domain`, testata su JVM con testi inventati.
- Dipendenze Android (ML Kit, PDF, fotocamera) dietro interfacce sostituibili con finti nei test dei ViewModel.
- Riuso delle regole esistenti: i buoni confermati passano da `VoucherRules` e `VoucherRepository` come l'inserimento manuale.

**Non-Goals:**
- Fotocamera integrata (CameraX), anteprima live, ritaglio guidato.
- Backend OCR in cloud.
- Ricevuta del distributore da PDF o galleria.
- Modifiche allo schema del database o conservazione delle immagini.

## Decisions

### 1. Parsing puro nel dominio
Package `domain/ocr` (associazione per prossimità, decisa con l'utente: ogni PIN di 12 cifre apre un buono; importi con `EUR`/`€`, date e S/N si associano al PIN più vicino nelle righe circostanti; scadenza = data vicino a "scad"/"valid", acquisto = data dello scontrino): `VoucherTextParser` riceve il testo (righe in ordine di lettura, per pagina) e restituisce una lista di `VoucherCandidate` con campi nullable (PIN, valore, scadenza, S/N, acquisto); `ReceiptTextParser` restituisce `ReceiptReading(remainingCents?, dispensedCents?)`; una funzione pura `proposeRemaining(currentCents, reading)` produce la proposta (residuo letto, calcolato, incoerente, non disponibile). Un campo ambiguo resta `null`. `VoucherCandidate.toString()` maschera il PIN come `Voucher`.

Parametri confermati dall'utente (tutti da rivedere sui campioni):
- Finestra di prossimità: 6 righe attorno al PIN.
- Date: `gg/mm/aaaa` e `gg/mm/aa`, con separatori `/`, `-` o `.`.
- Ricevuta del distributore: etichette del residuo `residu`, `rimanen`, `saldo`, `disponibil`; etichette dell'erogato `erogat`, `erogaz`, `importo`, `totale`, `rifornit`. Una riga con etichette di entrambi i tipi vale come residuo.
- Erogato maggiore del residuo attuale: proposta `Inconsistent`. Un residuo letto maggiore del residuo attuale non viene bloccato dal parser: lo respinge la validazione alla conferma.

Alternativa scartata: parsing dentro i ViewModel, non testabile senza Android.

### 2. Riconoscimento dietro interfaccia
`TextRecognizer` (interfaccia, `suspend fun recognize(bitmap): RecognizedText`) con implementazione `MlKitTextRecognizer` sul modello latino incluso nell'APK (`com.google.mlkit:text-recognition`, non la variante via Play Services, per funzionare senza download). `DocumentTextSource` decide per ogni pagina PDF: testo estratto con PdfBox-Android se presente, altrimenti render con `PdfRenderer` a risoluzione fissa (circa 300 dpi, con tetto in pixel) e OCR. Registrati in `AppContainer`.

Testo dei PDF: **PdfBox-Android** (Apache 2.0), con regole R8/keep necessarie. Alternative scartate: iText (AGPL), solo render + OCR (meno preciso sui PDF testuali, già esatti all'origine).

Nessun limite di pagine: si esaminano tutte. L'elaborazione è pagina per pagina in un `Flow` che emette l'avanzamento (`pagina n di N`); ogni bitmap viene riciclata prima della pagina successiva, così la memoria non cresce con il numero di pagine. La coroutine è annullabile: l'annullamento chiude documento e renderer ed elimina i temporanei. Alternativa scartata: limite fisso (es. 10 pagine), che rischiava di ignorare buoni in fondo a scontrini lunghi.

Alternativa scartata: ML Kit via Play Services (modello scaricato al primo uso: APK più piccolo ma richiede rete la prima volta).

### 3. Acquisizione con intent di sistema
- Foto: `ActivityResultContracts.TakePicture` su un URI di `FileProvider` che punta a `cacheDir/scan/`; nessun permesso `CAMERA` (dichiararlo obbligherebbe a richiederlo anche per l'intent).
- Immagine e PDF: `ActivityResultContracts.OpenDocument` con tipi `image/*` e `application/pdf`; l'URI si legge in streaming, senza copia persistente.
- Il file in `cacheDir/scan/` viene cancellato al termine o all'annullamento, e la cartella viene svuotata all'avvio dell'app per eliminare residui di un'uscita anomala.

### 4. Navigazione e UI
Nuove route: `scan` (scelta sorgente, riconoscimento in corso), `scan/review` (revisione per-buono: conferma, correggi, scarta), `receipt/{id}` (foto ricevuta e proposta del residuo). Package `ui/scan`. La correzione riusa i campi e la validazione del form esistente. I candidati vivono solo nel ViewModel condiviso dal grafo `scan` (nessun argomento di navigazione con il PIN, nessun `SavedStateHandle` con il testo): alla morte del processo si perdono, scelta accettata per non serializzare dati sensibili.

### 5. Riservatezza
Nessun log (come oggi). Il testo riconosciuto non viene salvato né passato tra schermate fuori dal ViewModel. La revisione mostra il PIN in chiaro per la correzione (decisione dell'utente) e applica `FLAG_SECURE` con lo stesso `DisposableEffect` della schermata del codice. È un'eccezione alla regola attuale di CLAUDE.md ("il PIN in chiaro compare solo in `ui/code`"): CLAUDE.md va aggiornato in fase di implementazione, non in questa fase.

### 6. Formati osservati

Formati reali esaminati (solo descritti; nessun numero reale nel repository):

- **A. Scontrino del supermercato** (PDF testuale o foto della versione cartacea). Una testata con una riga per buono acquistato ("EGIFT CARD Q8" seguito dal taglio, es. "100E", e dal prezzo pagato, spesso scontato), totale, righe di pagamento e data/ora. Poi un blocco per buono delimitato da "RICEVUTA SERVIZIO VIRTUALE": riga "EGIFT CARD Q8 <taglio>E", etichetta "PIN:" con il PIN sulla stessa riga o sulla successiva, "S/N", "Scadenza:", testo fisso, codici di autorizzazione, riferimenti e terminale (numeri non di 12 cifre), data/ora. In fondo blocchi "RICEVUTA DI PAGAMENTO" (carta mascherata, codice autorizzazione, residuo carta, importo). Nella foto la data/ora di un blocco può comparire subito sopra il delimitatore del successivo.
- **B. Ricevuta della colonnina (vecchio formato)**, foto: totale erogato con "Eur", prezzo al litro "Eur/L" con tre decimali, quantità in litri, codici di transazione e cassa, "Residuo codice" senza valuta, numero di utilizzi disponibili, data di scadenza, frase finale che contiene "residuo" senza importo.
- **C. Ricevuta Q8 Easy**, foto: codici terminale e autorizzazione, "Residuo conto" senza valuta, prezzo "€/L" con tre decimali, volume in litri, "IMPORTO" con "€".

Regole adottate:

- Buoni: se la pagina contiene il delimitatore "RICEVUTA SERVIZIO VIRTUALE" viene divisa in blocchi e ogni blocco è letto da solo; testata e blocchi di pagamento non producono buoni (i prezzi pagati e gli importi di pagamento non diventano mai il valore). PIN dopo l'etichetta "PIN" (stessa riga o successiva), sempre esattamente 12 cifre; valore nominale da "<n>E" su una riga "GIFT CARD"/"Q8", oltre agli importi con € o EUR; scadenza da "Scadenza"; data d'acquisto = l'ultima data del blocco non di scadenza. Senza delimitatori resta la prossimità a 6 righe.
- Ricevute: importo accettato anche senza valuta sulla riga dell'etichetta; "disponibil" non è più un'etichetta del residuo (falso positivo sul numero di utilizzi); prezzi al litro (€/L, Eur/L, tre decimali) e volumi in litri ignorati; un'etichetta senza importo prende la riga successiva solo se questa contiene soltanto un importo.
- Righe ricostruite per posizione (`domain/ocr/OcrLayout`, usata da `MlKitTextRecognizer`): ML Kit raggruppa il testo in blocchi, quindi le etichette a sinistra ("Residuo conto", "TML") e i valori a destra ("14,99", "55049999") della stessa riga stampata arrivano in blocchi e ordine diversi. Le righe con riquadro sono riunite in righe di stampa dal centro verticale (stessa riga se i centri distano meno di metà dell'altezza mediana, o se si sovrappongono verticalmente per oltre il 50% dell'altezza minore), ordinate dall'alto in basso e da sinistra a destra, unite con due spazi ("Residuo conto  14,99"). L'inclinazione (1-3°) è compensata con la mediana degli angoli dei lati superiori dei riquadri. Le righe senza riquadro restano in coda nell'ordine originale. Etichetta e valore su righe separate restano comunque coperti dalla regola della riga successiva.
- Tolleranze OCR (verificate dai campioni sintetici in `app/src/test/resources/ocr-samples/` con `OcrSamplesTest`). Prima del parsing ogni riga è normalizzata: le lettere O/o diventano 0 e l/I diventano 1 solo quando toccano una cifra (`23,4O`, `2O28`); lo spazio dopo il separatore decimale è tolto (`35, 01`); una "E" dopo un importo con decimali vale come € (`35,01 E`). Il punto decimale è accettato (`14.99`). Le etichette tollerano 0/1 al posto di o/l/i (`Tota1e`, `C0DE`, `PlN:`); fra "S/N" e il seriale sono ammessi fino a quattro caratteri spuri. Etichetta e valore su righe separate (colonne lette da ML Kit) restano coperti dalla regola della riga successiva; il PIN spezzato in gruppi 4-4-4 è ricomposto e, poiché spazi e trattini sono il formato di stampa normale, non è segnalato come corretto (lo è solo se la riga è stata normalizzata, es. O→0, l/I→1). Restano esclusi: PIN con 11 o 13 cifre (il buono è scartato, va inserito a mano), il prezzo pagato come valore, "Utilizzi disponibili" come residuo; "S"→5 non è applicato (nessun campo lo richiede e aumenterebbe i falsi positivi). Una data illeggibile resta `null`.

## Risks / Trade-offs

- [Formato dei documenti ignoto, nessun esempio reale] → euristiche di prossimità basate su ipotesi; servono campioni anonimizzati o inventati forniti dall'utente prima di finalizzare il parser. Il parser è isolato e coperto da test, quindi correggibile senza toccare la UI.
- [Accuratezza OCR su scontrini termici] → campi incerti lasciati vuoti, conferma sempre obbligatoria; se insufficiente si riconsidera un backend cloud (decisione esistente).
- [Dimensione APK] → modello latino incluso (alcuni MB); accettato per il funzionamento offline.
- [Tempo e memoria su PDF lunghi, senza limite di pagine] → una pagina alla volta, bitmap riciclata, tetto in pixel, avanzamento visibile e annullamento.
- [Confusione tra PIN e altri numeri di 12 cifre sullo scontrino] → associazione per prossimità a etichette; la revisione mostra tutti i candidati.

## Migration Plan

Nessuna migrazione: database invariato. Rollback togliendo le route e le dipendenze.
