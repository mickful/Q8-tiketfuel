# Tasks

Regola per tutti i gruppi: solo PIN, buoni e ricevute inventati in test, anteprime e prove manuali. Nessun documento reale nel repository.

## 1. Tema e font

- [x] 1.1 Aggiungere in `res/font` Plus Jakarta Sans nei pesi 400/500/600/700/800 e il testo della licenza OFL; verificare che `assembleDebug` termini con `BUILD SUCCESSFUL` e che non ci siano font scaricabili
- [x] 1.2 Creare `ui/theme` (`Color.kt` con token chiari e scuri, `Type.kt`, `Shape.kt`, `Theme.kt` con `TiketfuelTheme(darkTheme = isSystemInDarkTheme())`, `StatusColors` via `CompositionLocal`), nessun interruttore in app; usarlo in `MainActivity` e impostare lo sfondo di finestra nel tema XML (anche variante `values-night`); verificare con `assembleDebug` e all'avvio sul telefono in entrambe le modalità (senza lampo di colore sbagliato)
- [x] 1.3 Creare la funzione pura `contrastRatio` (WCAG 2.x) in `ui/theme` con test JVM su valori noti, e un test che verifichi tutte le coppie testo/sfondo di entrambe le palette (tabelle del design, ≥4,5:1) e la riga esaurita con opacità 0,65; verificare con `testDebugUnitTest`
- [x] 1.4 Portare `ui/common/Formatting.kt` ai colori di stato del tema; verificare che nessuna schermata usi più colori o dimensioni di testo fissi (ricerca nel codice)

## 2. Elenco

- [x] 2.1 Aggiungere `VoucherFilter` e lo stato del filtro a `VoucherListViewModel` (filtro dopo `sortedForList`, totale sull'archivio intero); verificare con test JVM e repository finto gli scenari di "Elenco dei buoni" (in scadenza, esauriti, tutti con scaduti, totale con filtro, filtro vuoto)
- [x] 2.2 Creare i composable condivisi `VoucherTicket`, perforazione tratteggiata e pillole di filtro; verificare con test Compose/Robolectric (o anteprime) che l'etichetta di stato sia presente per ogni stato e che la pillola selezionata sia distinta
- [x] 2.3 Riscrivere `VoucherListScreen`: titolo "Disponibili", totale a 40sp, pulsante tondo "+" con il menu esistente e `contentDescription`, filtri, biglietti, stato vuoto e "nessun buono per il filtro"; verificare sul telefono tutti gli stati e che il menu offra ancora manuale, foto, immagine e PDF
- [x] 2.4 Sbiadire l'intera riga dei buoni esauriti (opacità 0,65, tutto il testo in colore primario, matrice `#CFC8BD` chiara / `#3A3D39` scura); verificare con il test dei contrasti (task 1.3) e sul telefono in entrambe le modalità
- [x] 2.5 Adattare perforazioni, incavi e pillole alla palette scura (perforazione = colore di fondo, matrice in scadenza invertita, pillola selezionata chiara); verificare sul telefono in modalità scura

## 3. Dettaglio e altre schermate

- [x] 3.1 Riscrivere `VoucherDetailScreen` con indietro tondo, card unica (parte alta in accento, perforazione, griglia 2 colonne), pulsanti a pillola "Mostra codice" e "Aggiorna residuo" (un solo pulsante con menu "Da ricevuta (foto)" / "A mano"), modifica ed eliminazione invariati, e punto di estensione per "Utilizzi" senza segnaposto; verificare sul telefono che PIN mascherato, codice, ricevuta e aggiornamento funzionino come prima
- [x] 3.2 Applicare il tema a form, acquisizione, revisione, ricevuta con adattamenti minimi; verificare sul telefono che le schermate siano leggibili e che revisione e codice mantengano `FLAG_SECURE`

## 4. Chiusura

- [x] 4.1 Verificare l'accessibilità: target ≥48dp, `contentDescription` su "+", indietro e simboli, stato in testo, biglietti a 1,3x senza testo tagliato (prova manuale con dimensione del testo di sistema aumentata)
- [x] 4.2 Aggiornare `CLAUDE.md` (stato corrente: tema `ui/theme` chiaro e scuro secondo il sistema, font in `res/font`, filtri dell'elenco, schermata del codice sempre chiara)
- [x] 4.3 Eseguire `./gradlew lintDebug testDebugUnitTest assembleDebug` e verificare `BUILD SUCCESSFUL`

## Workflow follow-up

Verifiche manuali non eseguite prima dell'archiviazione (22/12/2026), spostate qui:

- 1.5 Verificare sul telefono gli importi in 800 con letter-spacing negativo e cifre tabulari (Open Question del design)
- 3.3 Adeguare la schermata del codice: sempre chiara anche con il sistema in modalità scura, sfondo bianco, testo `#000000`, barcode nero su bianco con margine libero, font dell'app; verificare con un lettore di codici a barre che il barcode di un PIN inventato venga letto e che la schermata resti chiara in modalità scura
- 4.4 Provare l'app sul telefono con buoni inventati: tutti gli stati, filtri, dettaglio, acquisizione da documento, modalità aereo, modalità chiara e scura (cambio del tema di sistema con l'app aperta), schermata del codice (chiara anche in modalità scura)
