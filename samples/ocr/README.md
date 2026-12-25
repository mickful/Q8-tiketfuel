# Campioni OCR per le prove su dispositivo

Documenti SINTETICI con dati inventati (vedi `app/src/test/resources/ocr-samples/README.md`): PDF testuali `A1`–`A5` (scontrino del supermercato, A4 su più pagine) e PNG `B1`, `B2`, `C1`–`C4`, `D1`–`D3` che imitano scontrini termici (monospazio a 40 colonne, etichette a sinistra e valori a destra), piu' le varianti `*_foto.png` con difetti da fotografia: rotazione 1-3 gradi, prospettiva e curvatura della carta, ombra, rumore, sfocatura, righe sbiadite, sfondo grigio; `C4_foto.png` e' anche stropicciata (righe ondulate, pieghe), per il secondo tentativo sul residuo. Copiali sul dispositivo o inquadrali da uno schermo.

Rigenerazione (dalla radice del repo):

    python samples/ocr/tools/gen_samples.py      # testi, expected.json, PDF
    pwsh samples/ocr/tools/render_png.ps1        # PNG (System.Drawing, solo Windows)
