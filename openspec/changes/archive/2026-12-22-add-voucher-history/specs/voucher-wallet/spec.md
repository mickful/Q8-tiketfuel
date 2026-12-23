## MODIFIED Requirements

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

#### Scenario: Movimento registrato
- **WHEN** l'utente salva un nuovo residuo, a mano o da ricevuta
- **THEN** il residuo e il movimento corrispondente nello storico del buono sono salvati insieme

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
