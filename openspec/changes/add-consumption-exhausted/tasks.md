## 1. Esaurito

- [ ] 1.1 `MovementKind.EXHAUSTED`, `RemainingSource.EXHAUSTED`, repository: movimento Esaurito in transazione; test (movimento, nessun movimento se già a zero); `MigrationTest` ancora verde
- [ ] 1.2 Scelta "L'ho esaurito" (icona Check) in "Quanto è rimasto?" solo con residuo > 0, finestra di conferma con residuo attuale
- [ ] 1.3 Etichetta "Esaurito" e icona a spunta nella sezione Utilizzi

## 2. Consumo

- [ ] 2.1 `monthlyConsumption` in `domain` con test (solo cali, confini, mesi vuoti, percentuale, media)
- [ ] 2.2 Query del DAO dei movimenti in un intervallo di date, test
- [ ] 2.3 `ConsumptionViewModel` (movimenti + buoni, mese selezionato, PIN solo mascherato), test
- [ ] 2.4 Schermata del consumo come nel mockup: importo, confronto, media, barre toccabili e accessibili, pannello utilizzi del mese; rotta `consumption`, icona grafico nella home; stringhe; aggiornare CLAUDE.md

## 3. Verifica

- [ ] 3.1 `./gradlew lintDebug testDebugUnitTest assembleDebug`
- [ ] 3.2 Verifica sull'emulatore: esaurito con conferma e annulla, consumo con più mesi (date dei movimenti inventate), selezione barre, chiaro e scuro, testo a 1,3×
