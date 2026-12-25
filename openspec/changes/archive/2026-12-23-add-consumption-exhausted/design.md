# Design

## Context

Lo storico (`voucher_movements`) registra per ogni movimento tipo, data (`occurredOn`, epoch day), importo con segno (`amountCents`). Il tipo è una colonna TEXT mappata sull'enum `MovementKind`. Riferimento visivo: mockup "J · Consumo mensile" e "J · Residuo" sul canvas.

## Goals / Non-Goals

**Goals**: esaurire un buono in un tocco con conferma; consumo mensile corretto e spiegabile dai movimenti.

**Non-Goals**: consumo per buono o per distributore, esportazione, litri o prezzi, notifiche sul consumo.

## Decisions

### Nuovo tipo di movimento senza migrazione
`MovementKind.EXHAUSTED` è un nuovo valore dell'enum; la colonna è TEXT, quindi lo schema 2 non cambia e Room non richiede una nuova versione. `updateRemaining(id, 0, RemainingSource.EXHAUSTED)` registra un movimento EXHAUSTED con importo `0 − residuo precedente`, nella stessa transazione. Se il residuo è già 0 nessun movimento (regola esistente "residuo invariato").

Rischio: una versione precedente dell'app che legge un movimento EXHAUSTED andrebbe in errore. Il downgrade non è supportato da Android senza disinstallare, quindi è accettabile.

### Conferma
"L'ho esaurito" apre una finestra di conferma ("Segnare il buono come esaurito? Il residuo passa da 12,40 € a 0,00 €") prima del salvataggio: un tocco per sbaglio azzererebbe credito vero.

### Calcolo del consumo
`monthlyConsumption(spends, today, months = 6): List<MonthConsumption(yearMonth, cents)>` in `domain`, pura, su `Spend(on, cents)`. La scelta dei movimenti che contano (RECEIPT, MANUAL ed EXHAUSTED con importo negativo) sta nel livello dati, `VoucherMovement.toSpendOrNull()`, così il dominio non dipende dalle entità Room; le spese si sommano per `YearMonth`. Restituisce sempre gli ultimi `months` mesi fino al mese di `today`, con zero per i mesi senza movimenti. Il confronto percentuale con il mese precedente è `null` se il mese precedente è zero (si mostra "Primo mese con consumi" invece della percentuale). La media è sui mesi con consumo maggiore di zero tra gli ultimi 6.

Alternativa scartata: saldo netto (cali meno aumenti), su scelta dell'utente: un residuo corretto al rialzo non è "consumo negativo".

### Dati per la schermata
Nuova query `VoucherMovementDao.observeBetween(fromEpochDay, toEpochDay): Flow<List<VoucherMovement>>` che restituisce i movimenti di quei 6 mesi con l'id del buono; il ViewModel ricava il PIN mascherato dai buoni già osservati (il PIN non passa nella query dei movimenti). Il ViewModel combina movimenti e buoni, calcola i mesi e la lista del mese selezionato (predefinito il mese corrente).

### Grafico
Barre disegnate con `Row` di `Box` arrotondati (come il mockup): altezza proporzionale al massimo dei 6 mesi, importo sopra ogni barra, etichetta del mese sotto, mese selezionato in colore pieno. Ogni barra è toccabile (48dp di larghezza minima) e ha una descrizione per i lettori di schermo ("dicembre 2026, 73,40 euro").

## Risks / Trade-offs

- [Consumo sottostimato se l'utente aggiorna raramente] → il dato è "cali registrati", lo dice il sottotitolo della schermata.
- [Movimenti dei buoni eliminati spariscono dal consumo] → coerente con lo storico; indicato nel design, non in UI.

## Migration Plan

Nessuna migrazione. `MigrationTest` resta valido.

## Open Questions

Nessuna.
