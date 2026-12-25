## ADDED Requirements

### Requirement: Conferma dell'aumento del residuo
Un nuovo residuo maggiore di quello attuale, scritto a mano, letto dalla ricevuta o cambiato da "Modifica" del buono, MUST essere salvato solo dopo una conferma esplicita che indica l'importo dell'aumento. Resta valido il limite tra zero e il valore nominale.

#### Scenario: Residuo in aumento confermato
- **WHEN** il residuo attuale è 20,00 EUR, l'utente scrive 30,00 EUR su un buono da 50,00 EUR e conferma "Il residuo aumenta di 10,00 €: confermi?"
- **THEN** il residuo diventa 30,00 EUR e lo storico registra un movimento di +10,00 EUR che non conta nel consumo

#### Scenario: Residuo in aumento annullato
- **WHEN** l'utente annulla la richiesta di conferma dell'aumento
- **THEN** il residuo non cambia e il valore scritto resta nel campo

#### Scenario: Aumento dalla modifica del buono
- **WHEN** l'utente, in "Modifica" di un buono con residuo 20,00 EUR, scrive 30,00 EUR e salva
- **THEN** l'app chiede la conferma dell'aumento di 10,00 EUR prima di salvare il buono

#### Scenario: Aumento da ricevuta
- **WHEN** la ricevuta propone 30,00 EUR per un buono con residuo 20,00 EUR e l'utente conferma il valore
- **THEN** prima del salvataggio l'app chiede la conferma dell'aumento di 10,00 EUR
