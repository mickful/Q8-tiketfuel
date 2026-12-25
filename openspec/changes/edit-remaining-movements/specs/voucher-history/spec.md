## ADDED Requirements

### Requirement: Correzione di un'operazione sul residuo
Toccando nello storico un movimento "Da ricevuta" o "A mano", anche non l'ultimo, l'utente MUST poter scegliere "Modifica", che chiede il residuo dopo quell'operazione precompilato, o "Elimina", che chiede conferma. Un movimento "Esaurito" MUST poter essere solo eliminato. I movimenti "Aggiunto" e "Modificato" MUST NOT essere modificabili dallo storico. Data e tipo del movimento MUST NOT cambiare; un movimento il cui importo diventa zero MUST essere eliminato.

#### Scenario: Eliminazione con conferma
- **WHEN** l'utente elimina il movimento "Da ricevuta" −10,00 EUR e conferma
- **THEN** il movimento sparisce dallo storico e il residuo del buono aumenta di 10,00 EUR

#### Scenario: Esaurito solo eliminabile
- **WHEN** l'utente tocca un movimento "Esaurito"
- **THEN** il dialog offre solo "Elimina"

#### Scenario: Movimenti non modificabili
- **WHEN** l'utente tocca un movimento "Aggiunto" o "Modificato"
- **THEN** non si apre alcuna azione di modifica

#### Scenario: Nessun PIN
- **WHEN** si aprono i dialog di modifica o eliminazione
- **THEN** mostrano solo date e importi, mai il PIN

### Requirement: Ricalcolo del residuo dopo una correzione
Dopo la modifica o l'eliminazione di un movimento l'app MUST ricalcolare il residuo del buono mantenendo invariati gli importi dei movimenti successivi, salvando residuo e movimento nella stessa transazione. Se il residuo dopo il movimento corretto o dopo uno dei successivi risultasse negativo o oltre il valore nominale, la correzione MUST essere rifiutata senza cambiare nulla. Il consumo mensile MUST riflettere gli importi corretti.

#### Scenario: Modifica di un'operazione intermedia
- **WHEN** un buono da 50,00 EUR ha i movimenti "A mano" −20,00 EUR (residuo 30,00) e poi "Da ricevuta" −10,00 EUR (residuo 20,00), e l'utente modifica il primo indicando 35,00 EUR come residuo dopo l'operazione
- **THEN** il primo movimento diventa −15,00 EUR, il secondo resta −10,00 EUR e il residuo del buono diventa 25,00 EUR

#### Scenario: Correzione fuori dai limiti
- **WHEN** una correzione porterebbe il residuo dopo un movimento successivo sotto zero
- **THEN** l'app mostra un errore e né il residuo né i movimenti cambiano

#### Scenario: Consumo corretto
- **WHEN** l'utente cambia un movimento di dicembre da −20,00 EUR a −15,00 EUR
- **THEN** il consumo di dicembre diminuisce di 5,00 EUR
