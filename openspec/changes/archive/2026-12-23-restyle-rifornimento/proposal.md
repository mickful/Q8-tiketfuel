# Proposal

## Why

Lo stile "Biglietto in Salvia" non convince l'utente: troppi pulsanti grandi, colori poco vivi, e il menu "Aggiorna residuo" (un `DropdownMenu` allineato a sinistra) non è alla pari del resto della grafica. Tra i mockup proposti l'utente ha scelto "J2 · Rifornimento": l'app parte da ciò che serve alla pompa (il buono da usare e il suo codice), sfondo giallo carburante, testo e card nere, pannelli bianchi che salgono dal basso, icone a tratto. Ha chiesto inoltre di poter scegliere il colore nelle impostazioni e di avere messaggi che cambiano per dare movimento alla home.

## What Changes

- **Tema**: nuova identità "Rifornimento". Il colore d'accento fa da sfondo della home e delle schermate di scelta; card e pulsanti principali sono neri; i pannelli (elenco, utilizzi, scelte) sono bianchi con angoli superiori arrotondati. Font **Sora** (licenza OFL) incluso nell'app al posto di Plus Jakarta Sans. Icone **Lucide** (ISC) come vettoriali nell'app, monocromatiche, al posto delle icone Material e di qualsiasi emoji.
- **Impostazioni** (nuova schermata, dall'icona in alto nella home): colore d'accento tra 5 predefiniti (Giallo, predefinito; Salvia; Azzurro; Corallo; Lilla) e tema Sistema / Chiaro / Scuro (predefinito Sistema). Le scelte restano tra un avvio e l'altro.
- **Home** (sostituisce l'elenco): in alto il totale utilizzabile, un messaggio che cambia a ogni apertura, la card nera del **buono suggerito** (quello utilizzabile che scade prima) con "Mostra codice", e sotto il pannello "Tutti i buoni" con i filtri esistenti (Tutti / In scadenza / Esauriti).
- **Messaggi a rotazione**: mix di frasi leggere ("Pronto per fare il pieno?") e messaggi sui dati ("Un buono scade tra 23 giorni"). Calcolati sul telefono dai dati locali, senza rete; non contengono mai il PIN.
- **Aggiorna residuo** e **Aggiungi buono**: schermate a tutta pagina con grandi scelte con icona (da ricevuta / a mano; foto, immagine, PDF, a mano) invece di menu a tendina.
- **Dettaglio**: residuo grande con barra di avanzamento, scadenza in parole, due pulsanti affiancati (Codice, Residuo), Modifica ed Elimina nel menu "⋯", sezione "Utilizzi" in un pannello bianco.
- **Codice**: resta chiaro e ad alto contrasto in ogni tema; in fondo "Aggiorna il residuo" porta alla scelta del residuo.
- Nessun cambiamento a database, OCR, regole di stato, storico o calcolo del totale. "L'ho esaurito" e il consumo mensile del mockup sono rimandati a una change successiva.

## Capabilities

### New Capabilities
<!-- nessuna -->

### Modified Capabilities
- `app-theme`: palette sostituita da colori d'accento selezionabili, tema scuro scelto in app oltre che dal sistema, font Sora, icone Lucide, messaggi a rotazione della home.
- `voucher-wallet`: l'elenco diventa la home con il buono suggerito; l'aggiornamento del residuo si sceglie in una schermata dedicata.

## Impact

- Codice: `ui/theme` riscritto (palette per accento × chiaro/scuro, `TiketfuelTheme(accent, darkMode)`), nuovo `ui/settings` con DataStore Preferences, nuovo `ui/home` al posto di `ui/list`, nuove schermate di scelta per residuo e aggiunta, `VoucherDetailScreen` e `VoucherCodeScreen` aggiornati, `ui/icons` con le icone Lucide come `ImageVector`. Funzioni pure in `domain`: `suggestedVoucher`, `homeMessages`.
- Dipendenze: `androidx.datastore:datastore-preferences` (nuova).
- Risorse: font Sora variabile in `res/font` con licenza OFL in `assets/licenses`; licenza Lucide (ISC) in `assets/licenses`; Plus Jakarta Sans rimosso; nuove stringhe.
- Navigazione: nuove rotte `settings`, `residuo/{id}`, `add/choose`.
- Test: contrasto di ogni accento in chiaro e scuro, `suggestedVoucher`, `homeMessages` (nessun PIN), persistenza delle impostazioni; verifica manuale sull'emulatore.
