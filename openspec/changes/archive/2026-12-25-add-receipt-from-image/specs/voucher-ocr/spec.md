## MODIFIED Requirements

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
