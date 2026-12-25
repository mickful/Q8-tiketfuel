# Proposal

## Why

Inserendo il residuo a mano si può scrivere un valore maggiore del residuo attuale: `checkRemaining` lo confronta solo con il valore nominale, e nello storico compare un "utilizzo" positivo senza che l'utente se ne accorga. Inoltre un'operazione sul residuo confermata per errore (cifra sbagliata, ricevuta del buono sbagliato) non si può più correggere: l'unico rimedio è un nuovo inserimento che lascia nello storico due movimenti incoerenti e falsa il consumo mensile.

## What Changes

- **Conferma dell'aumento**: un nuovo residuo maggiore di quello attuale resta ammesso (mai oltre il valore nominale, mai negativo) ma prima del salvataggio l'app chiede "Il residuo aumenta di X €: confermi?". Vale per l'inserimento a mano, per il residuo letto dalla ricevuta e per il residuo cambiato da "Modifica" del buono. Un aumento continua a non contare come consumo.
- **Modifica ed eliminazione delle operazioni sul residuo**: toccando una riga "Da ricevuta" o "A mano" dello storico (anche non l'ultima) si apre un dialog con "Modifica" ed "Elimina"; una riga "Esaurito" si può solo eliminare. La modifica chiede il residuo dopo quell'operazione; l'eliminazione chiede conferma. L'app ricalcola il residuo del buono mantenendo gli importi delle operazioni successive.
- Le righe "Aggiunto" e "Modificato" (valore, scadenza) non sono modificabili da qui: si correggono con "Modifica" del buono.
- Nessun cambio di schema Room.

## Capabilities

### New Capabilities
<!-- nessuna -->

### Modified Capabilities
- `voucher-wallet`: nuovo requisito di conferma quando il residuo aumenta.
- `voucher-history`: le operazioni sul residuo dello storico si possono modificare ed eliminare, con ricalcolo del residuo.

## Impact

- Codice: `VoucherMovementDao` (lettura e aggiornamento/eliminazione di un movimento), `VoucherRepository` (`editRemainingMovement`, `deleteRemainingMovement` in transazione), funzione pura di ricalcolo in `domain`, `VoucherDetailViewModel`/`VoucherDetailScreen` (tap sulla riga, dialog), `ChooseScreens`, `ReceiptViewModel`/`ReceiptScreen` e `VoucherFormViewModel`/`VoucherFormScreen` (conferma aumento), `strings.xml`.
- Consumo mensile: nessuna modifica al codice; si aggiorna da solo perché calcolato dai movimenti.
- Database: schema 2 invariato, nessuna Migration.
- Test: regole di ricalcolo, repository (Robolectric), ViewModel del dettaglio e della ricevuta.
