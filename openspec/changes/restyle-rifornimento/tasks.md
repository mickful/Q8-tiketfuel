## 1. Tema e impostazioni

- [ ] 1.1 Font Sora variabile in `res/font` con licenza OFL in `assets/licenses`; rimuovere Plus Jakarta Sans e la sua licenza
- [ ] 1.2 Icone Lucide come `ImageVector` in `ui/icons/Lucide.kt`, licenza ISC in `assets/licenses`
- [ ] 1.3 `ui/theme`: enum `AccentColor` (5 accenti), palette chiara e scura per accento, `TiketfuelTheme(accent, darkMode)`, colori di stato e riga esaurita
- [ ] 1.4 Test di contrasto per ogni accento in chiaro e scuro (adattare i colori finché passano)
- [ ] 1.5 Dipendenza DataStore Preferences, `SettingsRepository` (`Flow<AppSettings>`, predefiniti per valori assenti o sconosciuti) in `AppContainer`, test
- [ ] 1.6 `MainActivity` osserva le impostazioni e applica il tema

## 2. Dominio

- [ ] 2.1 `suggestedVoucher(vouchers, today)` con test (scadenza, parità, nessuno utilizzabile)
- [ ] 2.2 `homeMessages(vouchers, today)` come dati, con test (scadenza entro 30 giorni, totale, nessun PIN), stringhe con plurali

## 3. Schermate

- [ ] 3.1 Home: totale, messaggio a rotazione con dissolvenza (diverso dal precedente), card del buono suggerito, pannello "Tutti i buoni" con filtri, icone impostazioni e "+"
- [ ] 3.2 Impostazioni: scelta dell'accento (5 campioni) e del tema Sistema / Chiaro / Scuro
- [ ] 3.3 Schermata "Aggiungi buono" (foto, immagine, PDF, a mano) al posto del menu del "+"
- [ ] 3.4 Schermata "Quanto è rimasto?" (ricevuta, a mano) al posto del menu "Aggiorna residuo"
- [ ] 3.5 Dettaglio: residuo con barra, scadenza in giorni, pulsanti Codice / Residuo, menu "⋯" Modifica / Elimina, pannello Utilizzi
- [ ] 3.6 Codice: invariato nei colori, pulsante "Aggiorna il residuo" in fondo
- [ ] 3.7 Form, acquisizione, revisione: nuovo tema e icone, layout invariato; nessuna emoji rimasta
- [ ] 3.8 Navigazione: `home`, `settings`, `remaining/{id}`, `add/choose`; aggiornare CLAUDE.md

## 4. Verifica

- [ ] 4.1 `./gradlew lintDebug testDebugUnitTest assembleDebug`
- [ ] 4.2 Verifica sull'emulatore: ogni accento in chiaro e scuro, testo a 1,3×, lettore di schermo sulle icone, impostazioni dopo il riavvio, codice sempre nero su bianco
