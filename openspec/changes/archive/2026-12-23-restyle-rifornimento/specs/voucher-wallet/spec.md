## MODIFIED Requirements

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

### Requirement: Aggiornamento del residuo
L'utente MUST poter aggiornare il residuo dal dettaglio del buono o dalla schermata del codice, scegliendo in una schermata dedicata tra "Fotografa la ricevuta" e "Scrivo il residuo". A mano MUST poter impostare valori tra zero e il valore nominale; il valore proposto dalla foto della ricevuta del distributore MUST essere confermato prima del salvataggio. Portando il residuo a zero il buono SHALL diventare esaurito.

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

## ADDED Requirements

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
