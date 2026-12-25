# voucher-ocr Specification

## Purpose

Riconosce sul dispositivo i dati dei buoni carburante da foto, immagini e PDF, e il credito residuo dalla ricevuta del distributore, proponendoli all'utente per la conferma prima di ogni salvataggio.

## Requirements

### Requirement: Sorgenti per l'acquisizione dei buoni
L'utente MUST poter acquisire i dati dei buoni da una foto scattata con la fotocamera di sistema, da un'immagine scelta dal dispositivo o da un file PDF, anche di più pagine. L'acquisizione MUST usare la fotocamera e il selettore di file di sistema; l'app MUST NOT richiedere il permesso `CAMERA`.

#### Scenario: Foto dalla fotocamera
- **WHEN** l'utente sceglie "Fotografa" e scatta una foto di un buono
- **THEN** l'app avvia il riconoscimento sulla foto senza aver chiesto il permesso della fotocamera

#### Scenario: Immagine dal dispositivo
- **WHEN** l'utente sceglie un'immagine dal selettore di sistema
- **THEN** l'app avvia il riconoscimento su quell'immagine

#### Scenario: PDF di più pagine
- **WHEN** l'utente sceglie un PDF di tre pagine con un buono nella terza
- **THEN** l'app esamina tutte le pagine e propone il buono della terza

#### Scenario: Acquisizione annullata
- **WHEN** l'utente chiude la fotocamera o il selettore senza scegliere nulla
- **THEN** l'app torna alla schermata di partenza senza modifiche all'archivio

### Requirement: Lettura dei PDF
Per un PDF che contiene testo l'app MUST leggere il testo direttamente. Per le pagine senza testo l'app MUST riconoscerne il contenuto tramite OCR dell'immagine della pagina. Un PDF protetto da password o illeggibile MUST produrre un messaggio di errore, senza modifiche all'archivio.

#### Scenario: PDF testuale
- **WHEN** l'utente sceglie un PDF generato da un sistema di cassa che contiene il testo del buono
- **THEN** l'app propone il buono usando il testo del PDF

#### Scenario: PDF scansionato
- **WHEN** l'utente sceglie un PDF che contiene solo l'immagine dello scontrino
- **THEN** l'app propone il buono riconosciuto via OCR della pagina

#### Scenario: PDF protetto
- **WHEN** l'utente sceglie un PDF protetto da password
- **THEN** l'app mostra che il file non si può leggere e nessun buono viene proposto

### Requirement: Campi riconosciuti
Per ogni buono l'app MUST cercare PIN, valore nominale, scadenza, S/N e data d'acquisto. Un campo non riconosciuto con certezza MUST restare vuoto, mai indovinato. Il PIN MUST essere proposto solo se il testo contiene esattamente 12 cifre riconducibili a un buono.

#### Scenario: Tutti i campi
- **WHEN** il documento riporta PIN `1234 5678 9012`, valore 50,00 EUR, scadenza 18/12/2028, S/N e data d'acquisto
- **THEN** la revisione mostra tutti i campi precompilati con quei valori

#### Scenario: Scadenza non riconosciuta
- **WHEN** la scadenza nel documento è illeggibile
- **THEN** il campo scadenza è vuoto e la revisione indica che va inserita

#### Scenario: Nessun buono
- **WHEN** il documento non contiene alcun PIN di 12 cifre
- **THEN** l'app indica che non ha trovato buoni e offre l'inserimento manuale

### Requirement: Più buoni per documento
Quando un documento contiene più buoni, l'app MUST proporli tutti, ciascuno con i propri campi. Lo stesso PIN trovato più volte nel documento MUST essere proposto una sola volta.

#### Scenario: Scontrino con due buoni
- **WHEN** lo scontrino contiene due buoni con PIN diversi
- **THEN** la revisione propone due buoni distinti

#### Scenario: PIN ripetuto
- **WHEN** lo stesso PIN compare due volte nel documento
- **THEN** la revisione propone quel buono una sola volta

### Requirement: Revisione e conferma dei buoni riconosciuti
L'utente MUST poter confermare, correggere o scartare ciascun buono proposto. Un buono MUST essere salvato solo dopo la conferma esplicita dell'utente e solo se rispetta le regole dell'inserimento manuale (formato e unicità del PIN, valore, scadenza obbligatoria).

#### Scenario: Conferma dopo correzione
- **WHEN** l'utente corregge il valore di un buono proposto e lo conferma
- **THEN** il buono viene salvato con il valore corretto e residuo uguale al valore

#### Scenario: Buono scartato
- **WHEN** l'utente scarta uno dei due buoni proposti e conferma l'altro
- **THEN** solo il buono confermato è nell'archivio

#### Scenario: PIN già in archivio
- **WHEN** un buono proposto ha un PIN già salvato
- **THEN** la revisione indica che il buono è già nell'archivio e non lo salva

#### Scenario: Uscita senza conferma
- **WHEN** l'utente esce dalla revisione senza confermare
- **THEN** nessun buono proposto viene salvato

### Requirement: Residuo dalla ricevuta del distributore
Dal dettaglio di un buono l'utente MUST poter acquisire la ricevuta della colonnina fotografandola o scegliendo un'immagine dal dispositivo con il selettore di sistema; per la ricevuta il PDF non è accettato. Se l'app riconosce il credito residuo lo MUST proporre; se riconosce solo l'importo erogato MUST proporre il residuo attuale meno l'importo. Il residuo proposto MUST essere salvato solo dopo conferma, con le regole del residuo.

#### Scenario: Residuo riconosciuto
- **WHEN** la ricevuta riporta residuo 32,40 EUR
- **THEN** l'app propone 32,40 EUR come nuovo residuo

#### Scenario: Solo importo erogato
- **WHEN** il buono ha residuo 50,00 EUR e la ricevuta riporta solo un importo erogato di 17,60 EUR
- **THEN** l'app propone 32,40 EUR come nuovo residuo

#### Scenario: Nulla riconosciuto
- **WHEN** la ricevuta non contiene né residuo né importo riconoscibili
- **THEN** l'app lo indica e lascia inserire il residuo a mano

#### Scenario: Importo maggiore del residuo
- **WHEN** l'importo erogato riconosciuto supera il residuo attuale
- **THEN** l'app non propone un residuo negativo e chiede di inserirlo a mano

#### Scenario: Ricevuta dalla galleria
- **WHEN** l'utente sceglie dalla galleria la foto di una ricevuta che riporta residuo 32,40 EUR
- **THEN** l'app propone 32,40 EUR come nuovo residuo e lo salva solo dopo conferma

#### Scenario: Selettore annullato
- **WHEN** l'utente apre il selettore di immagini per la ricevuta e torna indietro senza scegliere
- **THEN** il residuo resta invariato e non viene registrato alcun movimento

### Requirement: Incoerenza della ricevuta
Se la ricevuta riporta sia il residuo sia l'importo erogato e il residuo non è uguale al residuo attuale meno l'importo, l'app MUST segnalare l'incoerenza prima della conferma, proponendo il residuo letto sulla ricevuta.

#### Scenario: Valori incoerenti
- **WHEN** il buono ha residuo 50,00 EUR e la ricevuta riporta erogato 17,60 EUR e residuo 30,00 EUR
- **THEN** l'app propone 30,00 EUR e segnala che non coincide con 32,40 EUR calcolato

### Requirement: Avanzamento e annullamento del riconoscimento
L'app MUST esaminare tutte le pagine di un PDF, senza limite di numero. Durante il riconoscimento MUST mostrare l'avanzamento (pagina corrente sul totale) e MUST permettere di annullare; l'annullamento non salva nulla e non propone buoni.

#### Scenario: PDF lungo
- **WHEN** l'utente sceglie un PDF di 40 pagine
- **THEN** l'app mostra l'avanzamento pagina per pagina ed esamina tutte le 40 pagine

#### Scenario: Annullamento
- **WHEN** l'utente annulla durante il riconoscimento della pagina 5 di 40
- **THEN** il riconoscimento si interrompe, nessun buono viene proposto e l'archivio resta invariato

### Requirement: PIN in chiaro nella revisione
Nella schermata di revisione dei buoni riconosciuti il PIN MUST essere mostrato in chiaro, per poterlo verificare e correggere. Mentre è visibile, screenshot, registrazione dello schermo e anteprima nelle app recenti MUST essere bloccati, come nella schermata del codice.

#### Scenario: Verifica del PIN
- **WHEN** la revisione propone un buono con PIN `123456789012`
- **THEN** il PIN compare in chiaro nel formato `1234 5678 9012` ed è modificabile

#### Scenario: Screenshot della revisione
- **WHEN** l'utente prova a fare uno screenshot della revisione
- **THEN** il sistema non cattura il PIN

### Requirement: Riconoscimento sul dispositivo
Il riconoscimento di immagini, PDF e ricevute MUST avvenire sul dispositivo, senza connessione di rete e senza account.

#### Scenario: Modalità aereo
- **WHEN** il telefono è in modalità aereo e l'utente acquisisce un buono da foto
- **THEN** il riconoscimento funziona normalmente

### Requirement: Trattamento dei file acquisiti
L'app MUST NOT conservare foto, immagini, PDF o loro copie dopo il riconoscimento: i file temporanei creati dall'app MUST essere eliminati al termine, anche se l'utente annulla. Il testo riconosciuto MUST NOT comparire nei log né essere salvato.

#### Scenario: Dopo il riconoscimento
- **WHEN** l'utente completa o annulla una acquisizione da foto
- **THEN** nella memoria dell'app non resta alcuna copia della foto

#### Scenario: Log del testo riconosciuto
- **WHEN** l'app riconosce uno scontrino che contiene un PIN
- **THEN** i log di sistema dell'app non contengono né il PIN né il testo riconosciuto

### Requirement: Secondo tentativo sul residuo della ricevuta
Quando la ricevuta contiene l'etichetta del residuo ma nessun importo attribuibile, l'app MUST ripetere il riconoscimento, sul dispositivo, su un ritaglio dell'immagine attorno alla riga dell'etichetta, raddrizzato secondo l'inclinazione della riga. Un importo letto sul ritaglio MUST essere trattato come residuo letto dalla ricevuta, con le stesse regole di proposta e conferma.

#### Scenario: Valore recuperato
- **WHEN** la prima lettura trova "Residuo codice:" senza importo e il ritaglio della riga riporta "Residuo codice: 12,99"
- **THEN** l'app propone 12,99 EUR come residuo letto e lo salva solo dopo conferma

#### Scenario: Etichetta con importo
- **WHEN** la prima lettura trova già "Residuo codice: 23,40"
- **THEN** l'app non ripete il riconoscimento e propone 23,40 EUR

#### Scenario: Nessuna etichetta
- **WHEN** la ricevuta non contiene un'etichetta del residuo
- **THEN** l'app non ripete il riconoscimento e la proposta segue le regole esistenti

#### Scenario: Ricevuta inclinata
- **WHEN** la riga dell'etichetta è inclinata di 3 gradi
- **THEN** il ritaglio è raddrizzato di 3 gradi prima del riconoscimento

### Requirement: Ritaglio del residuo nella conferma
Se il residuo non è stato letto nemmeno al secondo tentativo, la schermata di conferma MUST mostrare il ritaglio dell'immagine attorno all'etichetta del residuo, per l'inserimento a mano. Il ritaglio MUST NOT essere salvato su disco né nell'archivio.

#### Scenario: Valore illeggibile
- **WHEN** né la prima lettura né il secondo tentativo trovano il valore del residuo
- **THEN** sopra il campo del residuo compare il ritaglio con la didascalia "Zona del residuo sulla ricevuta"

#### Scenario: Valore letto
- **WHEN** il residuo è stato letto
- **THEN** il ritaglio non compare
