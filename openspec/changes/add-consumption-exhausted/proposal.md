# Proposal

## Why

Il mockup "J2 · Rifornimento" scelto dall'utente prevede due funzioni che l'app non ha ancora: segnare un buono come esaurito con un tocco, senza scrivere "0,00", e vedere quanto si consuma ogni mese. Lo stile e lo storico dei movimenti esistono già (`restyle-rifornimento`, `voucher-history`), quindi entrambe si appoggiano a dati che l'app registra già.

## What Changes

- **"L'ho esaurito"**: terza scelta nella schermata "Quanto è rimasto sul buono?". Porta il residuo a zero dopo una conferma e registra un movimento di nuovo tipo **Esaurito**, con l'importo del calo e l'icona a spunta. Non compare se il residuo è già zero.
- **Consumo mensile**: nuova schermata dall'icona grafico in alto nella home.
  - Il consumo di un mese è la somma dei soli cali del residuo (da ricevuta, a mano, esaurito) registrati in quel mese, su tutti i buoni; aggiunte, aumenti e modifiche non contano.
  - La schermata mostra il mese corrente in grande, il confronto percentuale con il mese precedente e la media degli ultimi 6 mesi, un grafico a barre degli ultimi 6 mesi e, sotto, gli utilizzi del mese selezionato. Toccando una barra si seleziona quel mese.
  - I movimenti dei buoni eliminati non contano, perché lo storico si cancella con il buono.
- Nessuna migrazione: il tipo di movimento è salvato come testo, lo schema resta il 2.

## Capabilities

### New Capabilities
- `voucher-consumption`: calcolo e visualizzazione del consumo mensile dai movimenti di calo del residuo.

### Modified Capabilities
- `voucher-history`: nuovo tipo di movimento "Esaurito", con la sua etichetta nella sezione Utilizzi.
- `voucher-wallet`: "L'ho esaurito" tra le scelte di aggiornamento del residuo.

## Impact

- Codice: `MovementKind.EXHAUSTED`, `RemainingSource.EXHAUSTED` in `VoucherRepository.updateRemaining`; nuova query del DAO dei movimenti di calo in un intervallo di date; funzione pura `monthlyConsumption(movements, today)` in `domain`; nuova schermata `ui/consumption` con ViewModel, rotta `consumption`; terza scelta in `ui/choose`; etichetta e icona del nuovo tipo nel dettaglio.
- Nessuna dipendenza nuova; il grafico è disegnato con Compose.
- Test: repository (movimento Esaurito, nessun movimento se già a zero), `monthlyConsumption` (solo cali, confini del mese, mesi senza movimenti, percentuale con mese precedente a zero), ViewModel; verifica sull'emulatore.
- Prerequisito: `restyle-rifornimento` (PR #13). Questa change parte dal suo branch.
