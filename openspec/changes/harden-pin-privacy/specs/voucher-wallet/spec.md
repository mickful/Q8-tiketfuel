## MODIFIED Requirements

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

## ADDED Requirements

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
