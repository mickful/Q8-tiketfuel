## MODIFIED Requirements

### Requirement: Elenco dei buoni
L'elenco MUST mostrare per ogni buono il PIN mascherato, residuo, valore, scadenza e stato. I buoni attivi e in scadenza MUST comparire per primi, ordinati per scadenza crescente, seguiti da scaduti ed esauriti. Con archivio vuoto l'elenco SHALL invitare ad aggiungere un buono. I filtri "Tutti" (predefinito, tutti i buoni), "In scadenza" ed "Esauriti" MUST mostrare solo i buoni di quello stato, senza modificare il totale utilizzabile.

#### Scenario: Ordinamento
- **WHEN** l'archivio contiene un buono esaurito che scade nel 2027, un buono attivo che scade nel 2028 e uno in scadenza tra 10 giorni
- **THEN** l'ordine è: in scadenza tra 10 giorni, attivo del 2028, esaurito

#### Scenario: Archivio vuoto
- **WHEN** l'utente apre l'app per la prima volta
- **THEN** l'elenco è vuoto e mostra un invito ad aggiungere il primo buono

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
