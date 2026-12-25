## MODIFIED Requirements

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
