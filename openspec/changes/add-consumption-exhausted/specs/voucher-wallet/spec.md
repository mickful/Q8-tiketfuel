## ADDED Requirements

### Requirement: Segnare un buono come esaurito
La schermata "Quanto è rimasto sul buono?" MUST offrire la scelta "L'ho esaurito" quando il residuo è maggiore di zero. La scelta MUST chiedere conferma indicando il residuo attuale e, confermata, MUST portare il residuo a zero, rendendo il buono esaurito.

#### Scenario: Conferma
- **WHEN** il buono ha residuo 12,40 EUR, l'utente sceglie "L'ho esaurito" e conferma
- **THEN** il residuo diventa 0,00 EUR, il buono risulta esaurito e il totale utilizzabile cala di 12,40 EUR

#### Scenario: Annullamento
- **WHEN** l'utente sceglie "L'ho esaurito" e annulla la conferma
- **THEN** il residuo resta invariato e non viene registrato alcun movimento

#### Scenario: Già a zero
- **WHEN** il buono ha residuo 0,00 EUR e l'utente apre "Quanto è rimasto sul buono?"
- **THEN** la scelta "L'ho esaurito" non compare
