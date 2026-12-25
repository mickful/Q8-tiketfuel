# app-theme Specification

## Purpose

Definire l'aspetto dell'app: palette chiara e scura, colori di stato, font e stili degli importi, con contrasto verificato su ogni coppia testo/sfondo.

## Requirements

### Requirement: Palette dell'app
L'app MUST usare in tutte le schermate la palette "Rifornimento": colore d'accento scelto dall'utente (Giallo `#FFD23F` se non scelto) come sfondo della home e delle schermate di scelta, card e pulsanti principali `#111111` con testo bianco o in accento, pannelli `#FFFFFF`, testo `#111111`. Ogni coppia testo/sfondo, per ogni accento, MUST avere contrasto di almeno 4,5:1.

#### Scenario: Contrasto del testo
- **WHEN** si misura il contrasto delle coppie testo/sfondo della palette chiara per ciascuno dei 5 accenti, incluse le etichette di stato sui pannelli e il testo sulla card nera
- **THEN** ogni coppia raggiunge almeno 4,5:1

#### Scenario: Colore di un buono in scadenza
- **WHEN** nel pannello compare un buono in scadenza
- **THEN** la sua etichetta di stato ha un colore diverso da quelle dei buoni attivi ed esauriti, con contrasto di almeno 4,5:1 sul pannello

#### Scenario: Primo avvio
- **WHEN** l'utente apre l'app senza aver mai scelto un colore
- **THEN** la home ha sfondo giallo `#FFD23F` e la card del buono suggerito è nera

### Requirement: Font incluso nell'app
Il testo dell'app MUST usare il font Sora, incluso nell'app. L'app MUST NOT scaricare font a runtime. Gli importi MUST essere in peso 800 con cifre tabulari e spaziatura tra le lettere leggermente negativa.

#### Scenario: Senza connessione
- **WHEN** l'app viene avviata la prima volta in modalità aereo
- **THEN** tutte le schermate usano Sora

#### Scenario: Importi allineati
- **WHEN** l'elenco mostra due residui, `8,00` e `111,11`
- **THEN** gli importi sono in peso 800 con cifre di larghezza uguale

### Requirement: Tema chiaro e scuro
L'app MUST offrire nelle impostazioni la scelta del tema tra Sistema (predefinito), Chiaro e Scuro. Con Sistema MUST seguire l'impostazione del telefono. In scuro lo sfondo MUST essere `#121212`, i pannelli `#1E1E1E`, il testo `#F2F0EA`, e l'accento MUST colorare la card del buono suggerito e i pulsanti principali. Ogni coppia testo/sfondo, per ogni accento, MUST avere contrasto di almeno 4,5:1.

#### Scenario: Sistema in modalità scura
- **WHEN** il tema dell'app è Sistema, il telefono è in modalità scura e l'utente apre l'app
- **THEN** l'app usa la palette scura

#### Scenario: Scuro forzato
- **WHEN** l'utente sceglie Scuro mentre il telefono è in modalità chiara
- **THEN** l'app passa subito alla palette scura e la mantiene ai successivi avvii

#### Scenario: Cambio di impostazione
- **WHEN** il tema dell'app è Sistema e l'utente cambia il tema del telefono mentre l'app è aperta
- **THEN** l'app passa alla palette corrispondente senza perdere la schermata corrente

#### Scenario: Contrasto in modalità scura
- **WHEN** si misura il contrasto delle coppie testo/sfondo della palette scura per ciascuno dei 5 accenti
- **THEN** ogni coppia raggiunge almeno 4,5:1

### Requirement: Buoni esauriti attenuati
Nel pannello dei buoni la riga di un buono esaurito MUST essere attenuata nel suo insieme, con tutto il testo nel colore di testo primario. L'opacità della riga MUST essere tale che il testo, così attenuato, mantenga un contrasto di almeno 4,5:1 con lo sfondo del pannello, in chiaro e in scuro.

#### Scenario: Contrasto della riga esaurita
- **WHEN** nel pannello compare un buono esaurito, in palette chiara o scura
- **THEN** il testo della riga ha contrasto di almeno 4,5:1 con lo sfondo e lo stato "Esaurito" è leggibile a parole

### Requirement: Accessibilità del tema
Ogni elemento toccabile MUST avere un'area di almeno 48dp. Ogni icona o elemento grafico che comunica informazioni o permette un'azione MUST avere una descrizione per i lettori di schermo. Lo stato di un buono MUST essere indicato anche dal testo dell'etichetta, non solo dal colore. I biglietti dell'elenco MUST restare leggibili e senza testo tagliato con il testo del sistema ingrandito a 1,3 volte.

#### Scenario: Stato senza colore
- **WHEN** un utente non distingue i colori guarda l'elenco
- **THEN** ogni biglietto riporta lo stato a parole (per esempio "In scadenza", "Esaurito")

#### Scenario: Testo ingrandito
- **WHEN** la dimensione del testo del sistema è 1,3 volte quella predefinita
- **THEN** PIN mascherato, residuo, etichetta e scadenza di ogni biglietto restano visibili per intero

#### Scenario: Pulsante tondo
- **WHEN** l'utente usa un lettore di schermo sul pulsante tondo "+"
- **THEN** il pulsante è annunciato come azione per aggiungere un buono

### Requirement: Schermata del codice ad alto contrasto
La schermata che mostra il PIN in chiaro e il barcode MUST restare chiara anche quando il sistema è in modalità scura, con sfondo bianco e testo nero `#000000`, senza elementi decorativi che ne riducano la leggibilità o la lettura del barcode, pur usando il font dell'app.

#### Scenario: Lettura del barcode
- **WHEN** viene mostrato il codice di un buono
- **THEN** il barcode è nero su fondo bianco con margine libero attorno, e il PIN è in nero su bianco

#### Scenario: Codice in modalità scura
- **WHEN** il sistema è in modalità scura e l'utente apre il codice di un buono
- **THEN** la schermata del codice ha comunque sfondo bianco e testo nero

### Requirement: Colore d'accento selezionabile
Le impostazioni MUST offrire 5 colori d'accento: Giallo (predefinito), Salvia, Azzurro, Corallo, Lilla. La scelta MUST applicarsi subito a tutte le schermate tranne quella del codice e MUST restare tra un avvio e l'altro. Un valore salvato non riconosciuto MUST essere trattato come Giallo.

#### Scenario: Cambio di colore
- **WHEN** l'utente sceglie Azzurro nelle impostazioni e torna alla home
- **THEN** lo sfondo della home è azzurro

#### Scenario: Riavvio
- **WHEN** l'utente ha scelto Corallo e Scuro, chiude l'app e la riapre
- **THEN** l'app si apre in scuro con accento corallo

#### Scenario: Codice invariato
- **WHEN** l'accento è Lilla e l'utente apre il codice di un buono
- **THEN** la schermata del codice resta nero su bianco

### Requirement: Icone a tratto
Le icone dell'app MUST essere icone vettoriali a tratto (Lucide) nel colore del testo che le circonda. L'app MUST NOT usare emoji come icone.

#### Scenario: Icona su card nera
- **WHEN** il pulsante "Fotografa la ricevuta" è su una card nera
- **THEN** l'icona della fotocamera è monocromatica, nel colore del testo o dell'accento, non un'immagine a colori

### Requirement: Messaggi a rotazione della home
La home MUST mostrare in alto un messaggio scelto a ogni apertura tra frasi fisse e messaggi calcolati dai dati locali (buoni in scadenza entro 30 giorni con i giorni mancanti, assenza di buoni utilizzabili; non il totale, già mostrato in alto). Il messaggio MUST cambiare rispetto all'apertura precedente quando ce n'è più di uno disponibile. I messaggi MUST NOT contenere il PIN né parti di esso e MUST NOT richiedere la rete.

#### Scenario: Buono in scadenza
- **WHEN** un buono utilizzabile scade tra 23 giorni
- **THEN** tra i messaggi possibili c'è "Un buono scade tra 23 giorni"

#### Scenario: Riapertura
- **WHEN** l'utente apre la home, esce e la riapre
- **THEN** il messaggio mostrato è diverso dal precedente

#### Scenario: Nessun PIN
- **WHEN** si generano tutti i messaggi possibili per un archivio con buoni di PIN noto
- **THEN** nessun messaggio contiene il PIN o una sua sequenza di 4 o più cifre consecutive
