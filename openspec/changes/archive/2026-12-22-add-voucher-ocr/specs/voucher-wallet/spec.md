## ADDED Requirements

### Requirement: Inserimento da documento
Oltre all'inserimento manuale, l'utente MUST poter aggiungere buoni acquisendoli da foto, immagine o PDF, secondo la capability `voucher-ocr`.

#### Scenario: Scelta del modo di inserimento
- **WHEN** l'utente sceglie di aggiungere un buono
- **THEN** può scegliere tra inserimento manuale e acquisizione da documento

## MODIFIED Requirements

### Requirement: PIN in chiaro su richiesta
Il PIN in chiaro MUST comparire solo dopo un'azione esplicita dell'utente nel dettaglio del buono, oppure nella revisione dei buoni riconosciuti da documento (capability `voucher-ocr`). Uscendo da quella schermata il PIN MUST tornare mascherato.

#### Scenario: Mostra il codice
- **WHEN** nel dettaglio l'utente tocca "Mostra il codice"
- **THEN** compare il PIN in chiaro a caratteri grandi, nel formato `1234 5678 9012`

#### Scenario: Ritorno al dettaglio
- **WHEN** l'utente torna indietro dalla schermata del codice e la riapre in seguito
- **THEN** il PIN è di nuovo mascherato finché non tocca ancora "Mostra il codice"

#### Scenario: Dopo la revisione
- **WHEN** l'utente conferma un buono nella revisione e apre il suo dettaglio
- **THEN** il dettaglio mostra il PIN mascherato

### Requirement: Aggiornamento del residuo
L'utente MUST poter impostare a mano il credito residuo di un buono, con valori tra zero e il valore nominale, oppure partire dal valore proposto dalla foto della ricevuta del distributore, che MUST essere confermato prima del salvataggio. Portando il residuo a zero il buono SHALL diventare esaurito.

#### Scenario: Dopo un rifornimento
- **WHEN** l'utente imposta il residuo di un buono da 50,00 EUR a 32,40 EUR
- **THEN** il dettaglio e l'elenco mostrano 32,40 EUR e il totale si aggiorna

#### Scenario: Residuo oltre il valore
- **WHEN** l'utente imposta 60,00 EUR su un buono da 50,00 EUR
- **THEN** il residuo non viene salvato e il campo indica il massimo ammesso

#### Scenario: Residuo da ricevuta
- **WHEN** l'utente fotografa la ricevuta dal dettaglio del buono e conferma il residuo proposto
- **THEN** il dettaglio e l'elenco mostrano il nuovo residuo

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
