# voucher-history Specification

## Purpose

Tenere per ogni buono lo storico dei movimenti (aggiunta, aggiornamenti del residuo, modifiche dei dati) e mostrarlo nel dettaglio, così l'utente vede come si è arrivati al residuo attuale.

## Requirements

### Requirement: Movimento di aggiunta
Quando un buono viene salvato per la prima volta, a mano o da documento, l'app MUST registrare un movimento "Aggiunto" con importo pari al valore nominale. La data del movimento SHALL essere la data d'acquisto se presente, altrimenti la data di inserimento.

#### Scenario: Buono con data d'acquisto
- **WHEN** l'utente salva un buono da 50,00 EUR acquistato il 19/12/2026
- **THEN** lo storico contiene un movimento "Aggiunto" del 19/12/2026 di 50,00 EUR

#### Scenario: Buono senza data d'acquisto
- **WHEN** l'utente salva il 22/12/2026 un buono da 50,00 EUR senza data d'acquisto
- **THEN** lo storico contiene un movimento "Aggiunto" del 22/12/2026 di 50,00 EUR

#### Scenario: Buono confermato dalla revisione OCR
- **WHEN** l'utente conferma un buono riconosciuto da documento
- **THEN** lo storico contiene il movimento "Aggiunto" come per l'inserimento a mano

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

### Requirement: Movimento di modifica dei dati
Quando la modifica di un buono cambia il valore nominale o la scadenza, l'app MUST registrare un movimento "Modificato" con la data del giorno, il campo cambiato e i valori precedente e nuovo. Se la modifica cambia anche il residuo SHALL essere registrato anche il movimento di residuo "A mano". Le modifiche del solo PIN, del S/N o della data d'acquisto MUST NOT registrare movimenti.

#### Scenario: Scadenza corretta
- **WHEN** l'utente corregge la scadenza da 16/12/2028 a 18/12/2028
- **THEN** lo storico contiene un movimento "Modificato" con la scadenza precedente e la nuova

#### Scenario: Solo PIN corretto
- **WHEN** l'utente corregge solo il PIN di un buono
- **THEN** non viene registrato alcun movimento

### Requirement: Nessun PIN nello storico
Lo storico MUST NOT contenere il PIN, sue parti, la sua versione mascherata o dati derivati dal PIN. Lo storico MUST NOT comparire nei log, essere inviato in rete o essere incluso nel backup automatico di Android.

#### Scenario: Modifica del PIN
- **WHEN** l'utente cambia il PIN di un buono e apre il dettaglio
- **THEN** nessuna riga di "Utilizzi" mostra il PIN vecchio o nuovo, in chiaro o mascherato

### Requirement: Coerenza tra buono e storico
Il cambiamento di un buono e il movimento corrispondente MUST essere salvati insieme: se uno dei due non può essere salvato, nessuno dei due SHALL essere salvato.

#### Scenario: Salvataggio non riuscito
- **WHEN** il salvataggio di un buono fallisce, per esempio per PIN duplicato o buono non più esistente
- **THEN** lo storico non contiene alcun movimento per quel tentativo

### Requirement: Eliminazione dello storico con il buono
Eliminando un buono l'app MUST eliminare anche tutti i suoi movimenti.

#### Scenario: Buono eliminato
- **WHEN** l'utente conferma l'eliminazione di un buono con tre movimenti
- **THEN** nell'archivio non resta alcun movimento di quel buono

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

### Requirement: Elenco limitato con Mostra tutti
La sezione "Utilizzi" MUST mostrare al massimo gli ultimi 5 movimenti. Se i movimenti sono più di 5, la sezione SHALL offrire "Mostra tutti", che espande l'elenco sul posto, senza una nuova schermata.

#### Scenario: Più di cinque movimenti
- **WHEN** un buono ha 7 movimenti e l'utente apre il dettaglio
- **THEN** la sezione mostra i 5 più recenti e "Mostra tutti"

#### Scenario: Espansione
- **WHEN** l'utente tocca "Mostra tutti"
- **THEN** la sezione mostra tutti i 7 movimenti nella stessa schermata

### Requirement: Valori vecchio e nuovo nei movimenti Modificato
Le righe "Modificato" MUST mostrare il campo cambiato con il valore precedente e il nuovo, nel formato italiano.

#### Scenario: Scadenza modificata
- **WHEN** la scadenza passa da 16/12/2028 a 18/12/2028
- **THEN** la riga mostra "Modificato · scadenza 16/12/2028 → 18/12/2028"

#### Scenario: Valore modificato
- **WHEN** il valore nominale passa da 50,00 EUR a 100,00 EUR
- **THEN** la riga mostra "Modificato · valore 50,00 € → 100,00 €"

### Requirement: Buono senza movimenti
Se un buono non ha movimenti, la sezione "Utilizzi" MUST indicarlo con il messaggio "Nessun movimento registrato".

#### Scenario: Buono precedente allo storico
- **WHEN** l'utente apre il dettaglio di un buono salvato prima dell'introduzione dello storico
- **THEN** la sezione "Utilizzi" mostra "Nessun movimento registrato"

### Requirement: Aggiornamento del database senza perdita di dati
All'aggiornamento dell'app da una versione senza storico, l'app MUST conservare tutti i buoni esistenti con tutti i loro dati e MUST NOT ricostruire movimenti per quei buoni.

#### Scenario: Aggiornamento dell'app
- **WHEN** l'utente con due buoni salvati installa la versione con lo storico
- **THEN** l'elenco mostra gli stessi due buoni con PIN, valori, residui e date invariati e il loro storico è vuoto

### Requirement: Correzione di un'operazione sul residuo
Toccando nello storico un movimento "Da ricevuta" o "A mano", anche non l'ultimo, l'utente MUST poter scegliere "Modifica", che chiede il residuo dopo quell'operazione precompilato, o "Elimina", che chiede conferma. Un movimento "Esaurito" MUST poter essere solo eliminato. I movimenti "Aggiunto" e "Modificato" MUST NOT essere modificabili dallo storico. Data e tipo del movimento MUST NOT cambiare; un movimento il cui importo diventa zero MUST essere eliminato.

#### Scenario: Eliminazione con conferma
- **WHEN** l'utente elimina il movimento "Da ricevuta" −10,00 EUR e conferma
- **THEN** il movimento sparisce dallo storico e il residuo del buono aumenta di 10,00 EUR

#### Scenario: Esaurito solo eliminabile
- **WHEN** l'utente tocca un movimento "Esaurito"
- **THEN** il dialog offre solo "Elimina"

#### Scenario: Movimenti non modificabili
- **WHEN** l'utente tocca un movimento "Aggiunto" o "Modificato"
- **THEN** non si apre alcuna azione di modifica

#### Scenario: Nessun PIN
- **WHEN** si aprono i dialog di modifica o eliminazione
- **THEN** mostrano solo date e importi, mai il PIN

### Requirement: Ricalcolo del residuo dopo una correzione
Dopo la modifica o l'eliminazione di un movimento l'app MUST ricalcolare il residuo del buono mantenendo invariati gli importi dei movimenti successivi, salvando residuo e movimento nella stessa transazione. Se il residuo dopo il movimento corretto o dopo uno dei successivi risultasse negativo o oltre il valore nominale, la correzione MUST essere rifiutata senza cambiare nulla. Il consumo mensile MUST riflettere gli importi corretti.

#### Scenario: Modifica di un'operazione intermedia
- **WHEN** un buono da 50,00 EUR ha i movimenti "A mano" −20,00 EUR (residuo 30,00) e poi "Da ricevuta" −10,00 EUR (residuo 20,00), e l'utente modifica il primo indicando 35,00 EUR come residuo dopo l'operazione
- **THEN** il primo movimento diventa −15,00 EUR, il secondo resta −10,00 EUR e il residuo del buono diventa 25,00 EUR

#### Scenario: Correzione fuori dai limiti
- **WHEN** una correzione porterebbe il residuo dopo un movimento successivo sotto zero
- **THEN** l'app mostra un errore e né il residuo né i movimenti cambiano

#### Scenario: Consumo corretto
- **WHEN** l'utente cambia un movimento di dicembre da −20,00 EUR a −15,00 EUR
- **THEN** il consumo di dicembre diminuisce di 5,00 EUR
