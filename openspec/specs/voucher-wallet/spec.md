# voucher-wallet Specification

## Purpose

Tiene sul telefono l'archivio dei buoni carburante Q8 Ticketfuel dell'utente: credito residuo, scadenza e stato di ogni buono, e il PIN da usare alla colonnina, mostrato solo su richiesta e protetto da diffusione accidentale.

## Requirements

### Requirement: Archivio solo locale
L'app MUST conservare i buoni in un database sul dispositivo, che persiste tra un avvio e l'altro. L'archivio dei buoni MUST funzionare senza connessione e MUST NOT inviare dati dei buoni in rete.

#### Scenario: Riavvio dell'app
- **WHEN** l'utente inserisce un buono, chiude l'app e la riapre
- **THEN** il buono è ancora nell'elenco con gli stessi dati

#### Scenario: Senza connessione
- **WHEN** il telefono è in modalità aereo
- **THEN** elenco, inserimento, modifica e visualizzazione del codice funzionano normalmente

### Requirement: Dati di un buono
Ogni buono MUST avere PIN, valore nominale, credito residuo e data di scadenza. Numero di serie (S/N) e data d'acquisto SHALL essere facoltativi.

#### Scenario: Buono con soli dati obbligatori
- **WHEN** l'utente salva un buono indicando PIN, valore e scadenza, senza S/N e data d'acquisto
- **THEN** il buono viene salvato e i campi facoltativi risultano vuoti

#### Scenario: Campo obbligatorio mancante
- **WHEN** l'utente prova a salvare un buono senza scadenza
- **THEN** il buono non viene salvato e il campo scadenza indica che è obbligatorio

### Requirement: Formato del PIN
Il PIN MUST essere composto da esattamente 12 cifre. Spazi e trattini digitati dall'utente SHALL essere ignorati. Il PIN in chiaro MUST essere mostrato in tre gruppi di quattro cifre.

#### Scenario: PIN valido con spazi
- **WHEN** l'utente digita `1234 5678 9012`
- **THEN** il PIN viene accettato e salvato come `123456789012`

#### Scenario: PIN troppo corto
- **WHEN** l'utente digita 11 cifre
- **THEN** il buono non viene salvato e il campo PIN indica che servono 12 cifre

#### Scenario: PIN con lettere
- **WHEN** l'utente digita `12345678901A`
- **THEN** il buono non viene salvato e il campo PIN indica che sono ammesse solo cifre

### Requirement: PIN univoco
L'archivio MUST NOT contenere due buoni con lo stesso PIN. Un inserimento o una modifica che produrrebbe un PIN duplicato MUST essere rifiutato con un messaggio che lo indica.

#### Scenario: Buono già presente
- **WHEN** l'utente inserisce un PIN già salvato
- **THEN** il buono non viene salvato e il messaggio indica che quel buono è già nell'archivio

### Requirement: Valore e credito residuo
Il valore nominale MUST essere maggiore di zero. Il credito residuo MUST essere compreso tra zero e il valore nominale. Un nuovo buono SHALL avere credito residuo uguale al valore nominale. Gli importi MUST essere espressi in euro con due decimali.

#### Scenario: Nuovo buono
- **WHEN** l'utente salva un buono da 50,00 EUR
- **THEN** il credito residuo è 50,00 EUR

#### Scenario: Valore non valido
- **WHEN** l'utente indica un valore di 0,00 EUR
- **THEN** il buono non viene salvato e il campo valore indica che deve essere maggiore di zero

### Requirement: Stato del buono
Ogni buono MUST avere uno stato calcolato in quest'ordine: esaurito se il residuo è zero; scaduto se la data di scadenza è passata; in scadenza se mancano 30 giorni o meno; altrimenti attivo. Un buono MUST restare valido per tutto il giorno della scadenza.

#### Scenario: Ultimo giorno di validità
- **WHEN** oggi è il 18/12/2028 e il buono scade il 18/12/2028 con residuo 20,00 EUR
- **THEN** lo stato è in scadenza

#### Scenario: Scaduto
- **WHEN** oggi è il 19/12/2028 e il buono scade il 18/12/2028 con residuo 20,00 EUR
- **THEN** lo stato è scaduto

#### Scenario: Esaurito e scaduto
- **WHEN** un buono ha residuo zero e la scadenza è passata
- **THEN** lo stato è esaurito

#### Scenario: Attivo
- **WHEN** mancano 31 giorni alla scadenza e il residuo è maggiore di zero
- **THEN** lo stato è attivo

### Requirement: Elenco dei buoni
La home MUST mostrare, in un pannello, l'elenco dei buoni con per ciascuno PIN mascherato, residuo, valore, scadenza e stato. Nell'elenco i buoni attivi e in scadenza MUST comparire per primi, ordinati per scadenza crescente, seguiti da scaduti ed esauriti. Con archivio vuoto la home SHALL invitare ad aggiungere un buono. I filtri "Tutti" (predefinito, tutti i buoni), "In scadenza" ed "Esauriti" MUST mostrare solo i buoni di quello stato senza modificare il totale né il buono suggerito.

#### Scenario: Ordinamento
- **WHEN** l'archivio contiene un buono esaurito che scade nel 2027, un buono attivo che scade nel 2028 e uno in scadenza tra 10 giorni
- **THEN** l'ordine è: in scadenza tra 10 giorni, attivo del 2028, esaurito

#### Scenario: Archivio vuoto
- **WHEN** l'utente apre l'app per la prima volta
- **THEN** la home non mostra un buono suggerito e invita ad aggiungere il primo buono

#### Scenario: Filtro in scadenza
- **WHEN** l'archivio contiene un buono attivo, uno in scadenza e uno esaurito e l'utente sceglie "In scadenza"
- **THEN** l'elenco mostra solo il buono in scadenza

#### Scenario: Filtro esauriti
- **WHEN** l'archivio contiene un buono attivo, uno esaurito e uno scaduto con residuo e l'utente sceglie "Esauriti"
- **THEN** l'elenco mostra solo il buono esaurito

#### Scenario: Tutti
- **WHEN** l'utente torna su "Tutti"
- **THEN** l'elenco mostra tutti i buoni, scaduti compresi, nell'ordine descritto

#### Scenario: Totale con filtro
- **WHEN** l'archivio contiene un buono attivo con 50,00 EUR e uno in scadenza con 32,40 EUR e l'utente sceglie "In scadenza"
- **THEN** il totale mostrato resta 82,40 EUR

#### Scenario: Filtro senza risultati
- **WHEN** nessun buono è in scadenza e l'utente sceglie "In scadenza"
- **THEN** l'elenco indica che non ci sono buoni in scadenza

### Requirement: Totale del credito utilizzabile
L'elenco MUST mostrare la somma dei residui dei buoni attivi e in scadenza. I buoni scaduti ed esauriti MUST NOT essere conteggiati.

#### Scenario: Buono scaduto escluso
- **WHEN** l'archivio contiene un buono attivo con 50,00 EUR, uno in scadenza con 32,40 EUR e uno scaduto con 15,00 EUR
- **THEN** il totale mostrato è 82,40 EUR

### Requirement: PIN mascherato
Nell'elenco e nel dettaglio il PIN MUST essere mostrato mascherato, con visibili solo le ultime quattro cifre.

#### Scenario: Elenco
- **WHEN** l'archivio contiene il buono con PIN `123456789012`
- **THEN** l'elenco mostra `•••• •••• 9012`

### Requirement: PIN in chiaro su richiesta
Il PIN in chiaro di un buono salvato MUST comparire solo dopo un'azione esplicita dell'utente nel dettaglio del buono o nella modifica del buono; compare inoltre nella revisione dei buoni riconosciuti da documento (capability `voucher-ocr`) e mentre l'utente lo scrive aggiungendo un buono. Uscendo da quella schermata il PIN MUST tornare mascherato.

#### Scenario: Mostra il codice
- **WHEN** nel dettaglio l'utente tocca "Mostra il codice"
- **THEN** compare il PIN in chiaro a caratteri grandi, nel formato `1234 5678 9012`

#### Scenario: Ritorno al dettaglio
- **WHEN** l'utente torna indietro dalla schermata del codice e la riapre in seguito
- **THEN** il PIN è di nuovo mascherato finché non tocca ancora "Mostra il codice"

#### Scenario: Dopo la revisione
- **WHEN** l'utente conferma un buono nella revisione e apre il suo dettaglio
- **THEN** il dettaglio mostra il PIN mascherato

#### Scenario: Aggiunta di un buono
- **WHEN** l'utente scrive il PIN aggiungendo un buono a mano
- **THEN** le cifre scritte sono visibili nel campo

### Requirement: Barcode sperimentale
Insieme al PIN in chiaro, l'app MUST mostrare un codice a barre Code 128 che codifica le 12 cifre del PIN, con l'indicazione che è sperimentale.

#### Scenario: Barcode leggibile
- **WHEN** viene mostrato il codice di un buono con PIN `123456789012`
- **THEN** un lettore di codici a barre che inquadra lo schermo legge `123456789012`

#### Scenario: Indicazione sperimentale
- **WHEN** viene mostrato il barcode
- **THEN** sotto il barcode compare l'indicazione che è sperimentale e che il PIN si può sempre digitare

### Requirement: Protezione della schermata del codice
Mentre il PIN in chiaro è visibile nella schermata del codice, lo schermo MUST restare acceso, e screenshot, registrazione dello schermo e anteprima nelle app recenti MUST essere bloccati. Lo stesso blocco MUST valere per tutto il modulo di un buono, in aggiunta e in modifica, e MUST restare attivo passando da una schermata protetta a un'altra.

#### Scenario: Screenshot
- **WHEN** l'utente prova a fare uno screenshot della schermata del codice
- **THEN** il sistema non cattura il PIN

#### Scenario: App recenti
- **WHEN** l'utente apre le app recenti mentre il codice è visibile
- **THEN** l'anteprima dell'app non mostra il PIN

#### Scenario: Screenshot del modulo
- **WHEN** l'utente prova a fare uno screenshot mentre aggiunge o modifica un buono
- **THEN** il sistema non cattura la schermata

#### Scenario: Due schermate protette di seguito
- **WHEN** l'utente lascia una schermata protetta e ne apre subito un'altra, durante la dissolvenza
- **THEN** il blocco resta attivo sulla nuova schermata

#### Scenario: Uscita dalla schermata protetta
- **WHEN** l'utente torna al dettaglio o alla home
- **THEN** gli screenshot sono di nuovo possibili

### Requirement: Aggiornamento del residuo
L'utente MUST poter aggiornare il residuo dal dettaglio del buono o dalla schermata del codice, scegliendo in una schermata dedicata tra "Fotografa la ricevuta", "Ricevuta dalla galleria" e "Scrivo il residuo". A mano MUST poter impostare valori tra zero e il valore nominale; il valore proposto dalla ricevuta del distributore MUST essere confermato prima del salvataggio. Portando il residuo a zero il buono SHALL diventare esaurito.

#### Scenario: Dopo un rifornimento
- **WHEN** l'utente imposta il residuo di un buono da 50,00 EUR a 32,40 EUR
- **THEN** il dettaglio e la home mostrano 32,40 EUR e il totale si aggiorna

#### Scenario: Residuo oltre il valore
- **WHEN** l'utente imposta 60,00 EUR su un buono da 50,00 EUR
- **THEN** il residuo non viene salvato e il campo indica il massimo ammesso

#### Scenario: Residuo da ricevuta
- **WHEN** l'utente fotografa la ricevuta dal dettaglio del buono e conferma il residuo proposto
- **THEN** il dettaglio e la home mostrano il nuovo residuo

#### Scenario: Movimento registrato
- **WHEN** l'utente salva un nuovo residuo, a mano o da ricevuta
- **THEN** il residuo e il movimento corrispondente nello storico del buono sono salvati insieme

#### Scenario: Dalla schermata del codice
- **WHEN** l'utente, dalla schermata del codice, tocca "Aggiorna il residuo"
- **THEN** si apre la scelta tra ricevuta e inserimento a mano per quel buono

#### Scenario: Ricevuta dalla galleria
- **WHEN** l'utente, in "Quanto è rimasto sul buono?", tocca "Ricevuta dalla galleria"
- **THEN** si apre il selettore di immagini di sistema e l'immagine scelta viene letta come la foto della ricevuta

### Requirement: Modifica di un buono
L'utente MUST poter modificare tutti i dati di un buono, con le stesse regole dell'inserimento.

#### Scenario: Correzione della scadenza
- **WHEN** l'utente corregge la scadenza di un buono da 16/12/2028 a 18/12/2028
- **THEN** il buono mostra la nuova scadenza e lo stato viene ricalcolato

#### Scenario: Modifica registrata nello storico
- **WHEN** l'utente cambia il valore nominale o la scadenza di un buono
- **THEN** il buono modificato e il movimento "Modificato" sono salvati insieme, senza il PIN

### Requirement: Eliminazione con conferma
L'eliminazione di un buono MUST richiedere una conferma esplicita che mostri il PIN mascherato e il residuo. Senza conferma il buono MUST restare nell'archivio.

#### Scenario: Eliminazione annullata
- **WHEN** l'utente sceglie di eliminare un buono e poi annulla la conferma
- **THEN** il buono resta nell'archivio invariato

#### Scenario: Eliminazione confermata
- **WHEN** l'utente conferma l'eliminazione
- **THEN** il buono scompare dall'elenco e il totale si aggiorna

#### Scenario: Storico eliminato con il buono
- **WHEN** l'utente conferma l'eliminazione di un buono con movimenti
- **THEN** anche tutti i movimenti di quel buono vengono eliminati

### Requirement: Nessuna diffusione del PIN
Il PIN MUST NOT comparire nei log dell'app né essere incluso nel backup automatico di Android. Lo stesso vale per le immagini, i PDF e il testo riconosciuto durante l'acquisizione, che MUST NOT essere conservati dall'app.

#### Scenario: Log
- **WHEN** l'utente inserisce, modifica e visualizza un buono
- **THEN** i log di sistema dell'app non contengono il PIN

#### Scenario: Backup
- **WHEN** Android esegue il backup automatico delle app
- **THEN** l'archivio dei buoni non viene incluso

#### Scenario: Acquisizione da documento
- **WHEN** l'utente acquisisce un buono da un PDF
- **THEN** né i log né la memoria dell'app conservano il PDF, le sue pagine o il testo riconosciuto

### Requirement: Inserimento da documento
Oltre all'inserimento manuale, l'utente MUST poter aggiungere buoni acquisendoli da foto, immagine o PDF, secondo la capability `voucher-ocr`.

#### Scenario: Scelta del modo di inserimento
- **WHEN** l'utente sceglie di aggiungere un buono
- **THEN** può scegliere tra inserimento manuale e acquisizione da documento

### Requirement: Buono suggerito
La home MUST proporre come buono suggerito, tra i buoni attivi o in scadenza con residuo maggiore di zero, quello con scadenza più vicina; a parità di scadenza quello con residuo minore. La card del buono suggerito MUST mostrare residuo, PIN mascherato, valore, giorni alla scadenza e un'azione per mostrarne il codice.

#### Scenario: Scadenza più vicina
- **WHEN** l'archivio contiene un buono attivo che scade a maggio 2027 e uno in scadenza tra 23 giorni
- **THEN** il buono suggerito è quello in scadenza tra 23 giorni

#### Scenario: Parità di scadenza
- **WHEN** due buoni attivi scadono lo stesso giorno con residui 40,00 EUR e 12,40 EUR
- **THEN** il buono suggerito è quello con 12,40 EUR

#### Scenario: Nessun buono utilizzabile
- **WHEN** tutti i buoni sono esauriti o scaduti
- **THEN** la home non mostra un buono suggerito e invita ad aggiungerne uno

#### Scenario: Codice in un tocco
- **WHEN** l'utente tocca "Mostra codice" sulla card del buono suggerito
- **THEN** si apre la schermata del codice di quel buono

### Requirement: Segnare un buono come esaurito
La schermata "Quanto è rimasto sul buono?" MUST offrire la scelta "L'ho esaurito" quando il residuo è maggiore di zero. La scelta MUST chiedere conferma indicando il residuo attuale e, confermata, MUST portare il residuo a zero, rendendo il buono esaurito.

#### Scenario: Conferma
- **WHEN** il buono ha residuo 12,40 EUR, l'utente sceglie "L'ho esaurito" e conferma
- **THEN** il residuo diventa 0,00 EUR, il buono risulta esaurito e il totale utilizzabile cala di 12,40 EUR

#### Scenario: Annullamento
- **WHEN** l'utente sceglie "L'ho esaurito" e annulla la conferma
- **THEN** il residuo resta invariato e non viene registrato alcun movimento

#### Scenario: Già a zero
- **WHEN** il buono ha residuo 0,00 EUR e l'utente apre "Quanto è rimasto sul buono?"
- **THEN** la scelta "L'ho esaurito" non compare

### Requirement: Conferma dell'aumento del residuo
Un nuovo residuo maggiore di quello attuale, scritto a mano, letto dalla ricevuta o cambiato da "Modifica" del buono, MUST essere salvato solo dopo una conferma esplicita che indica l'importo dell'aumento. Resta valido il limite tra zero e il valore nominale.

#### Scenario: Residuo in aumento confermato
- **WHEN** il residuo attuale è 20,00 EUR, l'utente scrive 30,00 EUR su un buono da 50,00 EUR e conferma "Il residuo aumenta di 10,00 €: confermi?"
- **THEN** il residuo diventa 30,00 EUR e lo storico registra un movimento di +10,00 EUR che non conta nel consumo

#### Scenario: Residuo in aumento annullato
- **WHEN** l'utente annulla la richiesta di conferma dell'aumento
- **THEN** il residuo non cambia e il valore scritto resta nel campo

#### Scenario: Aumento dalla modifica del buono
- **WHEN** l'utente, in "Modifica" di un buono con residuo 20,00 EUR, scrive 30,00 EUR e salva
- **THEN** l'app chiede la conferma dell'aumento di 10,00 EUR prima di salvare il buono

#### Scenario: Aumento da ricevuta
- **WHEN** la ricevuta propone 30,00 EUR per un buono con residuo 20,00 EUR e l'utente conferma il valore
- **THEN** prima del salvataggio l'app chiede la conferma dell'aumento di 10,00 EUR

### Requirement: PIN nella modifica del buono
In modifica il PIN MUST essere all'apertura mascherato, con visibili solo le ultime quattro cifre, e non modificabile; "Mostra" lo rende visibile e modificabile e "Nascondi" lo maschera di nuovo. Finché è mascherato le altre cifre MUST NOT essere esposte ai lettori di schermo, e il testo mascherato MUST NOT essere salvato come PIN.

#### Scenario: Apertura della modifica
- **WHEN** l'utente apre "Modifica" del buono con PIN `123456789012`
- **THEN** il campo PIN mostra `•••• •••• 9012` e non è modificabile

#### Scenario: Mostra e nascondi in modifica
- **WHEN** in "Modifica" l'utente tocca "Mostra" e poi "Nascondi"
- **THEN** il PIN compare in chiaro ed è modificabile, poi torna mascherato

#### Scenario: Salvataggio senza mostrare il PIN
- **WHEN** l'utente cambia il numero di serie e salva senza toccare "Mostra"
- **THEN** il PIN del buono resta invariato

#### Scenario: Errore sul PIN
- **WHEN** al salvataggio il PIN modificato risulta non valido o già presente
- **THEN** il PIN è visibile e il campo mostra l'errore

### Requirement: Nessun accesso alla rete
L'app MUST NOT richiedere permessi di accesso alla rete (`INTERNET`, `ACCESS_NETWORK_STATE`), neppure se dichiarati da una libreria inclusa. Il riconoscimento del testo MUST funzionare senza tali permessi.

#### Scenario: Permessi dell'app installata
- **WHEN** si esaminano i permessi richiesti dall'APK
- **THEN** non compaiono `INTERNET` né `ACCESS_NETWORK_STATE`

#### Scenario: OCR senza permessi di rete
- **WHEN** l'utente acquisisce un buono da foto, immagine o PDF
- **THEN** il testo viene riconosciuto sul dispositivo e l'app non si interrompe
