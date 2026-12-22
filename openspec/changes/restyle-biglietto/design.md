# Design

## Context

- Motivazione in `proposal.md`; requisiti in `specs/app-theme/spec.md` e nel delta di `specs/voucher-wallet/spec.md`.
- Oggi `MainActivity` usa `MaterialTheme { ... }` di default e il tema XML `Theme.Material.Light.NoActionBar`; non esiste `ui/theme` né `res/font`. I colori di stato sono in `ui/common/Formatting.kt` (`primary`, `error`, `outline`). L'elenco ha un `FloatingActionButton` con `DropdownMenu` (a mano / foto / immagine / PDF), `VoucherListViewModel` espone `VoucherListUiState` con `items` e `usableTotalCents`.
- Il mockup è quello scelto dall'utente tra più proposte; le palette alternative non sono usate ora.
- La CI esegue solo test JVM; non ci sono screenshot test.

## Goals / Non-Goals

**Goals:**
- Un tema unico (`TiketfuelTheme`) con colori, tipografia e forme; nessun colore o dimensione di testo fissato nelle schermate.
- Elenco a biglietti con filtri; dettaglio a card unica; resto dell'app coerente.
- Contrasti e accessibilità verificati.

**Non-Goals:**
- Tema scuro e colori dinamici (Material You).
- Storico utilizzi e sezione "Utilizzi" (`add-voucher-history`).
- Modifiche a dati, database, OCR, regole di stato, totale, navigazione.
- Screenshot test e nuove dipendenze.
- Layout nuovi per form, acquisizione, revisione, ricevuta.

## Decisions

### 1. Tema in `ui/theme`
`Color.kt` (token), `Type.kt` (`FontFamily` da `res/font`, `Typography`), `Shape.kt`, `Theme.kt` con `TiketfuelTheme` che costruisce un `lightColorScheme` mappando: `background` = fondo, `surface` = card, `onBackground`/`onSurface` = testo, `onSurfaceVariant` = testo secondario, `primary` = salvia (`onPrimary` bianco). Colori non rappresentabili in `ColorScheme` (matrici e etichette di stato) in una classe `StatusColors` esposta con un `CompositionLocal`. `Formatting.kt` ricava i colori di stato da lì. `MainActivity` usa `TiketfuelTheme`; il tema XML resta chiaro e imposta lo sfondo di finestra al fondo, per evitare il lampo bianco all'avvio.

Token e contrasti (calcolati con la formula WCAG 2.x):

| Coppia | Contrasto |
|---|---|
| testo `#22201D` su fondo `#F2F1EC` | 14,4 |
| testo su card `#FFFFFF` | 16,3 |
| secondario `#6B645B` su card | 5,8 |
| secondario su fondo | 5,2 |
| bianco su accento `#2F5D50` | 7,5 |
| bianco su matrice scura `#22201D` | 16,3 |
| etichetta in scadenza `#A1460F` su card | 6,2 |
| etichetta attivo `#2F6B3A` su card | 6,4 |
| testo `#22201D` su matrice esaurita `#CFC8BD` | 9,8 |

Tutte superano 4,5:1. Il compito 1.3 richiede di ricontrollarle con uno strumento prima della chiusura.

**Attenzione all'opacità degli esauriti**: la riga esaurita con opacità ridotta non deve far scendere i testi sotto 4,5:1. Il secondario `#6B645B` su bianco con opacità 0,6 scende a circa 2,4:1 (con 0,8, circa 3,7:1), quindi l'opacità ridotta si applica solo a matrice, PIN e residuo (testo primario con opacità 0,7: circa 6:1), mentre etichetta di stato e scadenza restano a piena opacità.

### 2. Font
Plus Jakarta Sans (OFL 1.1) in `res/font` come file statici per i pesi 400/500/600/700/800 (nomi in minuscolo con underscore, es. `plus_jakarta_sans_800.ttf`), con il testo della licenza in `app/src/main/assets/licenses/` o equivalente e voce nelle note di terze parti. Niente font scaricabili (`downloadable fonts`). Importi: stile con `fontWeight = 800`, `letterSpacing` leggermente negativo (circa -0,02em) e `fontFeatureSettings = "tnum"`. Da verificare sul telefono che Plus Jakarta Sans esponga le cifre tabulari; se non le espone, si usa una larghezza fissa per le cifre solo dove serve l'allineamento (nota in Open Questions).

### 3. Elenco
- Intestazione: titolo "Disponibili", totale utilizzabile a 40sp peso 800, pulsante tondo "+" (accento, 56dp) con `contentDescription` e lo stesso `DropdownMenu` esistente.
- Filtri: `enum VoucherFilter { ALL, EXPIRING, EXHAUSTED }` nello stato del `VoucherListViewModel` (`MutableStateFlow`, combinato con archivio e giorno corrente). Il filtro è applicato dopo `sortedForList`; `usableTotalCents` si calcola sull'archivio intero. Il filtro non sopravvive alla chiusura dell'app (stato di sessione, `SavedStateHandle` non necessario). Pillole alte 48dp: selezionata `#22201D` con testo bianco, le altre bianche.
- Biglietto (`VoucherTicket`): riga con altezza minima, forma con angoli arrotondati e card bianca. A sinistra matrice larga 96dp con il taglio ("50" con "€") nel colore di stato; il "taglio a 50/100" del mockup è l'incavo semicircolare nel bordo della matrice. A destra: PIN mascherato, etichetta di stato in testo, residuo (24sp, 800) e "scade gg/mm/aa". Tra matrice e corpo, bordo tratteggiato verticale (`PathEffect.dashPathEffect`) come perforazione. Il biglietto è un unico target toccabile che apre il dettaglio, descrizione per accessibilità unificata ("Buono da 50 euro, residuo 32,40, scade il ..., in scadenza").
- Font scaling 1,3: il corpo del biglietto va a capo anziché tagliare; altezza non fissa ma minima; la matrice mantiene 96dp con taglio in dimensione scalabile ma con tetto.
- Stato vuoto e "nessun buono per il filtro": testi in `strings.xml`.

### 4. Dettaglio
Pulsante indietro tondo bianco (48dp) con `contentDescription`. Card unica: parte alta in accento con "Buono 50 €", stato in maiuscoletto, residuo 56sp 800, riga "residuo, scade il ..."; perforazione tratteggiata orizzontale con incavi laterali; parte bassa a griglia di 2 colonne (PIN mascherato, Valore, S/N, Acquistato; S/N e acquisto assenti si mostrano come "-"). Sotto: pulsanti a pillola "Mostra codice alla colonnina" (nero, testo bianco) e "Aggiorna residuo da ricevuta" (bianco), poi l'aggiornamento manuale esistente, modifica ed eliminazione invariati. Il residuo a 56sp scala con il font: usa `autoSize`/riduzione fino a un minimo per importi lunghi.

Punto di estensione: la parte bassa della card è un `Column` di sezioni dopo la griglia; `add-voucher-history` aggiungerà lì (o subito sotto la card) la sezione "Utilizzi" senza cambiare la struttura. Questa change non mostra segnaposto.

### 5. Altre schermate
Form, acquisizione, revisione, ricevuta: solo tema (colori, font, forme dei campi e dei pulsanti), nessun cambio di struttura. Schermata del codice: fondo bianco e testo `#000000`, barcode invariato, nessuna decorazione; usa il font dell'app per il PIN; mantiene `FLAG_SECURE` e schermo acceso.

### 6. Accessibilità
Target ≥48dp per pillole, "+", indietro, righe; `contentDescription` per "+", indietro e simboli della matrice; stato in testo; verifica a 1,3x manuale.

### 7. Test
- Test JVM di `VoucherListViewModel` (repository finto): filtro Tutti/In scadenza/Esauriti, totale invariato col filtro, filtro vuoto, ritorno a Tutti.
- Test Compose/Robolectric (se la configurazione esistente lo consente senza nuove dipendenze) per `VoucherTicket` e le pillole: etichetta di stato presente, stato selezionato.
- Verifica manuale su telefono, con buoni inventati: tutti gli stati, testo 1,3x, modalità aereo, tema scuro del sistema, schermata del codice.

## Open Questions

1. **"Tutti" include gli scaduti?** Nessun filtro mostra i buoni scaduti con residuo se "Tutti" li escludesse. Raccomandazione: **"Tutti" mostra tutto, scaduti compresi**, nell'ordine esistente; "In scadenza" solo gli in scadenza; "Esauriti" solo gli esauriti (gli scaduti restano visibili solo in "Tutti"). Il testo del requisito riflette questa raccomandazione.
2. **Dove si vedono i soli scaduti?** Con la raccomandazione non c'è un filtro dedicato. Raccomandazione: non aggiungerlo ora; se serve, un quarto filtro "Scaduti" in una change successiva.
3. **Tema scuro.** Raccomandazione: solo chiaro per ora (Non-goal), da rivalutare con una palette scura dedicata.
4. **Cifre tabulari del font.** Se la versione statica del font non ha la caratteristica `tnum`, raccomandazione: tenere gli importi in 800 senza `tnum` e verificare l'allineamento sul telefono; valutare la variante con cifre tabulari solo se l'elenco appare disallineato.
5. **Filtro persistente?** Raccomandazione: no, riparte da "Tutti" a ogni apertura.

## Risks / Trade-offs

- [Opacità dei buoni esauriti riduce il contrasto] → opacità solo su matrice e testo primario, vedi Decisione 1.
- [Biglietto con testo ingrandito] → altezza non fissa e a capo; verifica a 1,3x.
- [Peso APK dei font] → cinque pesi statici, qualche centinaio di KB; accettato.
- [Rendering di perforazioni e incavi con `Canvas`] → forma disegnata a mano, più codice; limitata a due composable condivisi.

## Migration Plan

Nessuna migrazione: database e dati invariati. Rollback ripristinando `MaterialTheme` e le schermate precedenti.
