# voucher-consumption Specification

## Purpose

Mostrare quanto credito dei buoni l'utente consuma ogni mese, calcolato dai cali del residuo registrati nello storico.

## Requirements

### Requirement: Calcolo del consumo mensile
Il consumo di un mese MUST essere la somma, in valore assoluto, degli importi negativi dei movimenti "Da ricevuta", "A mano" ed "Esaurito" con data in quel mese, su tutti i buoni presenti. Aggiunte, aumenti del residuo e modifiche di valore o scadenza MUST NOT contare.

#### Scenario: Solo i cali
- **WHEN** a dicembre un buono ha "Aggiunto" +50,00, "Da ricevuta" −35,01 e "A mano" +7,60, e un altro "Esaurito" −12,40
- **THEN** il consumo di dicembre è 47,41 EUR

#### Scenario: Confine del mese
- **WHEN** un movimento "A mano" di −10,00 EUR ha data 30/11/2026 e uno di −5,00 EUR data 01/12/2026
- **THEN** novembre conta 10,00 EUR e dicembre 5,00 EUR

#### Scenario: Mese senza movimenti
- **WHEN** a ottobre non ci sono movimenti di calo
- **THEN** il consumo di ottobre è 0,00 EUR e il mese compare comunque nel grafico

### Requirement: Schermata del consumo
La home MUST offrire un'azione che apre la schermata del consumo. La schermata MUST mostrare il consumo del mese selezionato (predefinito il mese corrente), il confronto percentuale con il mese precedente, la media dei mesi con consumo tra gli ultimi 6, un grafico a barre degli ultimi 6 mesi e l'elenco dei movimenti di calo del mese selezionato con data, tipo, PIN mascherato e importo. Toccare una barra MUST selezionare quel mese. Il PIN MUST comparire solo mascherato.

#### Scenario: Apertura
- **WHEN** l'utente tocca l'icona del consumo nella home a dicembre 2026
- **THEN** vede il consumo di dicembre, le barre da luglio a dicembre e gli utilizzi di dicembre

#### Scenario: Confronto con il mese precedente
- **WHEN** novembre ha 50,00 EUR e dicembre 60,00 EUR
- **THEN** la schermata indica "+20 %" rispetto a novembre

#### Scenario: Mese precedente vuoto
- **WHEN** novembre ha 0,00 EUR e dicembre 30,00 EUR
- **THEN** la schermata non mostra una percentuale ma indica che è il primo mese con consumi

#### Scenario: Selezione di un mese
- **WHEN** l'utente tocca la barra di ottobre
- **THEN** importo in grande ed elenco mostrano ottobre

#### Scenario: Barre accessibili
- **WHEN** un lettore di schermo legge la barra di dicembre con 73,40 EUR
- **THEN** annuncia il mese, l'anno e l'importo
