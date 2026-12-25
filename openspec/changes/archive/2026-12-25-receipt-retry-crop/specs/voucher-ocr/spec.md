## ADDED Requirements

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
