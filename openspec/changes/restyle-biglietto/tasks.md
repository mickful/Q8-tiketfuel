# Tasks

Regola per tutti i gruppi: solo PIN, buoni e ricevute inventati in test, anteprime e prove manuali. Nessun documento reale nel repository.

## 1. Tema e font

- [ ] 1.1 Aggiungere in `res/font` Plus Jakarta Sans nei pesi 400/500/600/700/800 e il testo della licenza OFL; verificare che `assembleDebug` termini con `BUILD SUCCESSFUL` e che non ci siano font scaricabili
- [ ] 1.2 Creare `ui/theme` (`Color.kt`, `Type.kt`, `Shape.kt`, `Theme.kt` con `TiketfuelTheme`, `StatusColors` via `CompositionLocal`), solo tema chiaro; usarlo in `MainActivity` e impostare lo sfondo di finestra nel tema XML; verificare con `assembleDebug` e all'avvio sul telefono (senza lampo bianco)
- [ ] 1.3 Verificare i contrasti della palette con uno strumento (tutte le coppie del design ≥4,5:1) e riportare l'esito nel design; verificare gli importi in 800 con letter-spacing negativo e cifre tabulari (vedi Open Question 4)
- [ ] 1.4 Portare `ui/common/Formatting.kt` ai colori di stato del tema; verificare che nessuna schermata usi più colori o dimensioni di testo fissi (ricerca nel codice)

## 2. Elenco

- [ ] 2.1 Aggiungere `VoucherFilter` e lo stato del filtro a `VoucherListViewModel` (filtro dopo `sortedForList`, totale sull'archivio intero); verificare con test JVM e repository finto gli scenari di "Elenco dei buoni" (in scadenza, esauriti, tutti con scaduti, totale con filtro, filtro vuoto)
- [ ] 2.2 Creare i composable condivisi `VoucherTicket`, perforazione tratteggiata e pillole di filtro; verificare con test Compose/Robolectric (o anteprime) che l'etichetta di stato sia presente per ogni stato e che la pillola selezionata sia distinta
- [ ] 2.3 Riscrivere `VoucherListScreen`: titolo "Disponibili", totale a 40sp, pulsante tondo "+" con il menu esistente e `contentDescription`, filtri, biglietti, stato vuoto e "nessun buono per il filtro"; verificare sul telefono tutti gli stati e che il menu offra ancora manuale, foto, immagine e PDF
- [ ] 2.4 Applicare l'opacità ridotta ai buoni esauriti come da design (matrice, PIN, residuo; etichetta e scadenza a piena opacità); verificare il contrasto dei testi ≥4,5:1

## 3. Dettaglio e altre schermate

- [ ] 3.1 Riscrivere `VoucherDetailScreen` con indietro tondo, card unica (parte alta in accento, perforazione, griglia 2 colonne), pulsanti a pillola "Mostra codice alla colonnina" e "Aggiorna residuo da ricevuta", aggiornamento manuale, modifica ed eliminazione invariati, e punto di estensione per "Utilizzi" senza segnaposto; verificare sul telefono che PIN mascherato, codice, ricevuta e aggiornamento funzionino come prima
- [ ] 3.2 Applicare il tema a form, acquisizione, revisione, ricevuta con adattamenti minimi; verificare sul telefono che le schermate siano leggibili e che revisione e codice mantengano `FLAG_SECURE`
- [ ] 3.3 Adeguare la schermata del codice: sfondo bianco, testo `#000000`, barcode nero su bianco con margine libero, font dell'app; verificare con un lettore di codici a barre che il barcode di un PIN inventato venga letto

## 4. Chiusura

- [ ] 4.1 Verificare l'accessibilità: target ≥48dp, `contentDescription` su "+", indietro e simboli, stato in testo, biglietti a 1,3x senza testo tagliato (prova manuale con dimensione del testo di sistema aumentata)
- [ ] 4.2 Aggiornare `CLAUDE.md` (stato corrente: tema `ui/theme`, font in `res/font`, solo chiaro, filtri dell'elenco)
- [ ] 4.3 Eseguire `./gradlew lintDebug testDebugUnitTest assembleDebug` e verificare `BUILD SUCCESSFUL`
- [ ] 4.4 Provare l'app sul telefono con buoni inventati: tutti gli stati, filtri, dettaglio, acquisizione da documento, modalità aereo, tema scuro del sistema (l'app resta chiara), schermata del codice
