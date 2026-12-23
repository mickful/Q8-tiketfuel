## MODIFIED Requirements

### Requirement: Movimento di residuo
Ogni salvataggio che cambia il residuo MUST registrare un movimento con importo pari a nuovo residuo meno residuo precedente, data del giorno della conferma e origine "Da ricevuta" se il valore viene dalla ricevuta del distributore, "Esaurito" se viene dalla scelta "L'ho esaurito", "A mano" altrimenti. Un salvataggio che non cambia il residuo MUST NOT registrare movimenti.

#### Scenario: Residuo da ricevuta
- **WHEN** il buono ha residuo 50,00 EUR e il 21/12/2026 l'utente conferma 14,99 EUR proposto dalla ricevuta
- **THEN** lo storico contiene un movimento "Da ricevuta" del 21/12/2026 di −35,01 EUR

#### Scenario: Residuo a mano
- **WHEN** il buono ha residuo 32,40 EUR e l'utente imposta a mano 40,00 EUR
- **THEN** lo storico contiene un movimento "A mano" di +7,60 EUR

#### Scenario: Residuo invariato
- **WHEN** l'utente salva lo stesso residuo già registrato
- **THEN** non viene registrato alcun movimento

#### Scenario: Buono esaurito
- **WHEN** il buono ha residuo 12,40 EUR e l'utente conferma "L'ho esaurito"
- **THEN** lo storico contiene un movimento "Esaurito" di −12,40 EUR

### Requirement: Sezione Utilizzi nel dettaglio
Il dettaglio di un buono MUST mostrare sotto la card una sezione "Utilizzi" con i movimenti dal più recente al più vecchio; a parità di data prima l'ultimo registrato. Ogni riga SHALL mostrare data, etichetta ("Aggiunto", "Da ricevuta", "A mano", "Esaurito", "Modificato") e, per i movimenti di importo, l'importo con segno nel formato italiano. I colori SHALL venire dal tema, in versione chiara e scura.

#### Scenario: Righe del dettaglio
- **WHEN** un buono ha un movimento "Aggiunto" del 19/12/2026 di 50,00 EUR e uno "Da ricevuta" del 21/12/2026 di −35,01 EUR
- **THEN** la sezione mostra prima "21 dic · Da ricevuta −35,01 €" e poi "19 dic · Aggiunto 50,00 €"

#### Scenario: Aggiornamento immediato
- **WHEN** l'utente conferma un nuovo residuo dal dettaglio
- **THEN** la sezione "Utilizzi" mostra subito il nuovo movimento in cima

#### Scenario: Riga Esaurito
- **WHEN** un buono ha un movimento "Esaurito" del 22/12/2026 di −12,40 EUR
- **THEN** la sezione mostra "22 dic · Esaurito −12,40 €" con l'icona a spunta
