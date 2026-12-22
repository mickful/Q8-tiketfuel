## ADDED Requirements

### Requirement: Palette dell'app
L'app MUST usare in tutte le schermate la palette "Biglietto in Salvia": fondo `#F2F1EC`, superficie delle card `#FFFFFF`, testo `#22201D`, testo secondario `#6B645B`, accento salvia `#2F5D50`. I colori di stato MUST essere: in scadenza, matrice `#22201D` con testo bianco ed etichetta `#A1460F`; attivo, matrice in accento ed etichetta `#2F6B3A`; esaurito e scaduto, matrice `#CFC8BD` ed etichetta `#6B645B`. Ogni coppia testo/sfondo MUST avere contrasto di almeno 4,5:1.

#### Scenario: Contrasto del testo
- **WHEN** si misura il contrasto delle coppie testo/sfondo della palette, incluse le etichette di stato sulla card bianca e il testo bianco sulle matrici
- **THEN** ogni coppia raggiunge almeno 4,5:1

#### Scenario: Colore di un buono in scadenza
- **WHEN** nell'elenco compare un buono in scadenza
- **THEN** la sua matrice è `#22201D` con testo bianco e l'etichetta di stato è `#A1460F`

### Requirement: Font incluso nell'app
Il testo dell'app MUST usare il font Plus Jakarta Sans nei pesi 400, 500, 600, 700 e 800, incluso nell'app. L'app MUST NOT scaricare font a runtime. Gli importi MUST essere in peso 800 con cifre tabulari e spaziatura tra le lettere leggermente negativa.

#### Scenario: Senza connessione
- **WHEN** l'app viene avviata la prima volta in modalità aereo
- **THEN** tutte le schermate usano Plus Jakarta Sans

#### Scenario: Importi allineati
- **WHEN** l'elenco mostra due residui, `8,00` e `111,11`
- **THEN** gli importi sono in peso 800 con cifre di larghezza uguale

### Requirement: Solo tema chiaro
L'app MUST usare sempre il tema chiaro, indipendentemente dall'impostazione di tema del sistema.

#### Scenario: Sistema in modalità scura
- **WHEN** il telefono è impostato sul tema scuro e l'utente apre l'app
- **THEN** l'app usa la palette chiara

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
La schermata che mostra il PIN in chiaro e il barcode MUST mantenere sfondo bianco e testo nero `#000000`, senza elementi decorativi che ne riducano la leggibilità o la lettura del barcode, pur usando il font dell'app.

#### Scenario: Lettura del barcode
- **WHEN** viene mostrato il codice di un buono
- **THEN** il barcode è nero su fondo bianco con margine libero attorno, e il PIN è in nero su bianco
