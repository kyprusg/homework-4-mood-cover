# MoodCover benchmark

- Размер 640 × 400
- Итераций 1000000
- Seed 42
- Вариации и веса: `[WeightedVariation[variation=SWIRL, weight=0.65], WeightedVariation[variation=HORSESHOE, weight=0.35]]`
- Аффинные карты и RGB: `[ColoredAffine[transform=AffineTransform[a=0.56, b=-0.46, c=-0.62, d=0.46, e=0.56, f=-0.24], color=java.awt.Color[r=255,g=48,b=177]], ColoredAffine[transform=AffineTransform[a=0.52, b=0.39, c=0.6, d=-0.39, e=0.52, f=-0.33], color=java.awt.Color[r=51,g=255,b=191]], ColoredAffine[transform=AffineTransform[a=-0.49, b=-0.34, c=0.08, d=0.34, e=-0.49, f=0.6], color=java.awt.Color[r=200,g=255,b=39]]]`
- PNG (1 поток): `mr3-benchmark.png`

На режим приходится один прогрев и один замер. Запись PNG вне замера.

| Threads | Time ms | Speedup |
| ---: | ---: | ---: |
| 1 | 138.895 | 1.00 |
| 2 | 59.321 | 2.34 |
| 4 | 37.028 | 3.75 |
| 8 | 48.778 | 2.85 |
