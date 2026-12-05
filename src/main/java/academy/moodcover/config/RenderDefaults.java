package academy.moodcover.config;

import academy.moodcover.geometry.AffineTransform;
import academy.moodcover.geometry.Variation;
import java.awt.Color;
import java.util.List;

/** Встроенная композиция MR1 с тремя аффинными картами и четырьмя вариациями. */
public final class RenderDefaults {

    private static final List<ColoredAffine> AFFINES = List.of(
            new ColoredAffine(new AffineTransform(0.62, -0.28, -0.75, 0.28, 0.62, -0.30), new Color(255, 72, 98)),
            new ColoredAffine(new AffineTransform(0.54, 0.32, 0.60, -0.32, 0.54, -0.58), new Color(105, 173, 255)),
            new ColoredAffine(new AffineTransform(-0.52, -0.30, 0.05, 0.30, -0.52, 0.68), new Color(238, 164, 255)));

    private static final List<WeightedVariation> VARIATIONS = List.of(
            new WeightedVariation(Variation.SINUSOIDAL, 0.60),
            new WeightedVariation(Variation.SWIRL, 0.20),
            new WeightedVariation(Variation.HORSESHOE, 0.15),
            new WeightedVariation(Variation.SPHERICAL, 0.05));

    private RenderDefaults() {}

    /** Возвращает исходные карты MR1, чтобы использовать их в пресете chill. */
    static List<AffineTransform> chillTransforms() {
        return AFFINES.stream().map(ColoredAffine::transform).toList();
    }

    /** Возвращает базовые веса вариаций для пресета chill. */
    static List<WeightedVariation> chillVariations() {
        return VARIATIONS;
    }

    /** Собирает конфиг с геометрией MR1 и размерами из запроса пользователя. */
    public static RenderConfig create(int width, int height, int iterations) {
        return new RenderConfig(width, height, iterations, AFFINES, VARIATIONS);
    }
}
