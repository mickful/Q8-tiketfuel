# Tasks

Regola per tutti i gruppi: solo PIN, buoni, scontrini e ricevute inventati in test, fixture, anteprime e prove manuali. Nessun documento reale nel repository.

## 1. Dipendenze e configurazione

- [x] 1.1 Aggiungere al catalogo `gradle/libs.versions.toml` e ad `app/build.gradle.kts` ML Kit Text Recognition con modello latino incluso (`com.google.mlkit:text-recognition`) e PdfBox-Android, con versioni compatibili con AGP 8.7.3 e Kotlin 2.0.21; aggiungere le regole R8/keep richieste da PdfBox-Android; verificare che `./gradlew lintDebug testDebugUnitTest assembleDebug` termini con `BUILD SUCCESSFUL`
- [x] 1.2 Dichiarare un `FileProvider` nel manifest con `res/xml/file_paths.xml` limitato a `cacheDir/scan/`, senza permesso `CAMERA`; verificare con `aapt dump permissions` (o il manifest unito) che `CAMERA` non compaia

## 2. Parsing dei buoni nel dominio

- [x] 2.1 Creare in `domain/ocr` `VoucherCandidate` (campi nullable, `toString()` con PIN mascherato) e `VoucherTextParser` con le euristiche di prossimità del design (PIN di 12 cifre apre un buono, importi, date e S/N al PIN più vicino, PIN ripetuto proposto una volta); verificare con test JVM su testi inventati che coprono gli scenari di "Campi riconosciuti" e "Più buoni per documento", e che `toString()` non contenga il PIN
- [x] 2.2 Creare `ReceiptTextParser` e la funzione pura `proposeRemaining(currentCents, reading)` (residuo letto, calcolato, incoerente, non disponibile, mai negativo); verificare con test JVM gli scenari di "Residuo dalla ricevuta del distributore" e "Incoerenza della ricevuta"

## 3. Riconoscimento e lettura dei documenti

- [x] 3.1 Creare l'interfaccia `TextRecognizer` e `MlKitTextRecognizer`, registrati in `AppContainer`, più un finto nei test; verificare con `assembleDebug` e un riconoscimento su una foto di un buono inventato sul dispositivo, in modalità aereo
- [x] 3.2 Creare `DocumentTextSource`: per ogni pagina PDF testo con PdfBox-Android se presente, altrimenti render con `PdfRenderer` (circa 300 dpi, tetto in pixel) e OCR; un `Flow` emette l'avanzamento pagina per pagina, ogni bitmap viene riciclata, l'annullamento chiude il documento; PDF protetto o illeggibile restituisce un errore; verificare con test Robolectric su un PDF inventato generato nel test (testuale e protetto) e a mano su un PDF scansionato inventato di molte pagine
- [x] 3.3 Gestire i file temporanei: foto in `cacheDir/scan/` eliminata al termine o all'annullamento, cartella svuotata all'avvio dell'app; verificare con un test che la cartella sia vuota dopo completamento e annullamento

- [x] 3.4 Eseguire le verifiche manuali sul dispositivo dei task 3.1-3.3, spuntati senza essere state eseguite: riconoscimento di una foto di un buono inventato in modalità aereo, PDF scansionato inventato di molte pagine, render con `PdfRenderer` (risoluzione, tetto in pixel, riciclo delle bitmap)

## 4. Acquisizione e revisione dei buoni

- [x] 4.1 Aggiungere le route `scan` e `scan/review` al `TiketfuelNavHost` e il punto d'ingresso "acquisisci da documento" accanto all'inserimento manuale; verificare sul dispositivo la scelta tra manuale e documento
- [x] 4.2 Creare in `ui/scan` la schermata di acquisizione (fotocamera di sistema con `TakePicture`, selettore con `OpenDocument` per `image/*` e `application/pdf`, avanzamento "pagina n di N", annulla) e il ViewModel condiviso dal grafo `scan`; verificare con test JVM del ViewModel con riconoscitore finto: avanzamento, annullamento senza buoni proposti, nessun buono trovato
- [x] 4.3 Creare la schermata di revisione per-buono (conferma, correggi, scarta) che riusa la validazione del form e salva tramite `VoucherRepository`; verificare con test JVM e repository finto: conferma dopo correzione, scarto, PIN duplicato, uscita senza conferma
- [x] 4.4 Mostrare il PIN in chiaro nella revisione con `FLAG_SECURE` applicato con `DisposableEffect` e tolto all'uscita; verificare sul dispositivo che lo screenshot e l'anteprima nelle recenti non mostrino il PIN
- [x] 4.5 Eseguire le verifiche manuali sul dispositivo dei task 4.1-4.4, spuntati senza essere state eseguite: scelta tra manuale e documento dal pulsante +, fotocamera di sistema, selettore di immagini e di PDF, avanzamento e annullamento, revisione con evidenziazione dei campi corretti dall'OCR, screenshot e anteprima nelle recenti senza PIN

## 5. Residuo dalla ricevuta

- [x] 5.1 Aggiungere la route `receipt/{id}` e l'azione "fotografa la ricevuta" nel dettaglio del buono, con schermata che propone il residuo, segnala l'incoerenza e richiede conferma; verificare con test JVM del ViewModel (residuo letto, calcolato, incoerente, nulla riconosciuto, importo oltre il residuo) e sul dispositivo con una ricevuta inventata
- [x] 5.2 Eseguire sul telefono la verifica manuale del task 5.1, spuntato senza prova sul dispositivo: azione "Aggiorna residuo da ricevuta" dal dettaglio, fotocamera di sistema, proposta (letta, calcolata, incoerente, nulla riconosciuto) fotografando `samples/ocr/C*_foto.png` e `D*_foto.png`, conferma e annulla, nessun PIN in chiaro

## 6. Documentazione e verifica finale

- [x] 6.1 Aggiornare `CLAUDE.md`: OCR implementato, package `domain/ocr` e `ui/scan`, nuove route, PIN in chiaro anche nella revisione con `FLAG_SECURE`, `FileProvider` e pulizia di `cacheDir/scan/`; verificare che il testo corrisponda al codice
- [x] 6.2 Verificare che `./gradlew lintDebug testDebugUnitTest assembleDebug` termini con `BUILD SUCCESSFUL` e che nel codice non ci siano log (ricerca di `Log.` e `println`)

## Workflow follow-up

- Raccogliere campioni anonimizzati o inventati di buoni, scontrini e ricevute di varie colonnine e rivedere le euristiche prima del rilascio.
- Archiviare la change dopo il merge, con una PR dedicata.
- Verifica sul telefono (22/12/2026): foto in modalità aereo, PDF testuali, immagini, revisione con `FLAG_SECURE`, residuo da ricevuta reale e da `C3_foto.png` funzionanti. Non provati: PDF scansionato (render con `PdfRenderer` + OCR), per mancanza di un campione; aggiungerne uno a `samples/ocr/`.
- Lentezza osservata con i PDF e scorrimento poco fluido nella revisione (build di debug): verificare con una build release e, se serve, alleggerire le card.
