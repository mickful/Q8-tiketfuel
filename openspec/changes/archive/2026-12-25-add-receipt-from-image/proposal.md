# Proposal

## Why

Per la ricevuta del distributore l'app accetta solo una foto scattata al momento. Spesso però la ricevuta è già stata fotografata prima (alla pompa, con la fotocamera del telefono) o è uno screenshot: l'utente vuole poterla scegliere dalla galleria.

## What Changes

- In "Quanto è rimasto sul buono?" una nuova scelta **"Ricevuta dalla galleria"** (icona immagine), tra "Fotografa la ricevuta" e "Scrivo il residuo". Apre il selettore di immagini di sistema (`PickVisualMedia`, solo immagini); l'immagine scelta passa dallo stesso riconoscimento e dalla stessa proposta del residuo della foto, con conferma prima del salvataggio.
- Annullare il selettore riporta alla scelta senza modifiche.
- Solo immagini: il PDF della ricevuta resta escluso.
- Il movimento registrato resta "Da ricevuta".

## Capabilities

### New Capabilities
<!-- nessuna -->

### Modified Capabilities
- `voucher-ocr`: la ricevuta del distributore si acquisisce da foto o da un'immagine scelta dal dispositivo.
- `voucher-wallet`: la schermata di aggiornamento del residuo offre anche la ricevuta dalla galleria.

## Impact

- Codice: rotta `receipt/{id}?source={source}` (`camera` predefinito, `image`), `ReceiptScreen` avvia `TakePicture` o `PickVisualMedia`, `ReceiptViewModel` accetta un `Uri` di immagine oltre al file della foto (`DocumentTextSource` sa già leggere un'immagine); terza scelta in `ui/choose`; stringhe.
- Nessuna dipendenza nuova, nessun permesso nuovo (il selettore di sistema non richiede permessi di lettura).
- Test: ViewModel della ricevuta con immagine (proposta, annullamento); verifica sull'emulatore con un'immagine di ricevuta sintetica da `samples/ocr`.
