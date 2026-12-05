package academy.moodcover.config;

import static academy.moodcover.geometry.Variation.HORSESHOE;
import static academy.moodcover.geometry.Variation.SINUSOIDAL;
import static academy.moodcover.geometry.Variation.SPHERICAL;
import static academy.moodcover.geometry.Variation.SWIRL;

import academy.moodcover.geometry.AffineTransform;
import java.util.List;
import java.util.Locale;

/** Стартовые размеры, геометрия, веса и палитра для каждого настроения. */
record MoodPreset(
        int width,
        int height,
        int iterations,
        Palette palette,
        List<AffineTransform> transforms,
        List<WeightedVariation> variations) {

    private static final MoodPreset CHILL = new MoodPreset(
            1920, 1080, 2500, Palette.WARM, RenderDefaults.chillTransforms(), RenderDefaults.chillVariations());

    private static final MoodPreset ENERGY = new MoodPreset(
            1600,
            900,
            60000,
            Palette.NEON,
            List.of(
                    new AffineTransform(0.56, -0.46, -0.62, 0.46, 0.56, -0.24),
                    new AffineTransform(0.52, 0.39, 0.60, -0.39, 0.52, -0.33),
                    new AffineTransform(-0.49, -0.34, 0.08, 0.34, -0.49, 0.60)),
            List.of(new WeightedVariation(SWIRL, 0.65), new WeightedVariation(HORSESHOE, 0.35)));

    private static final MoodPreset FOCUS = new MoodPreset(
            1280,
            800,
            45000,
            Palette.COLD,
            List.of(
                    new AffineTransform(0.55, -0.15, -0.53, 0.15, 0.55, -0.15),
                    new AffineTransform(0.55, 0.15, 0.53, -0.15, 0.55, -0.15),
                    new AffineTransform(0.45, 0, 0, 0, 0.45, 0.50)),
            List.of(new WeightedVariation(SINUSOIDAL, 0.8), new WeightedVariation(SWIRL, 0.2)));

    private static final MoodPreset PARTY = new MoodPreset(
            1080,
            1080,
            80000,
            Palette.PASTEL,
            List.of(
                    new AffineTransform(0.48, -0.44, -0.53, 0.44, 0.48, -0.49),
                    new AffineTransform(0.48, 0.44, 0.53, -0.44, 0.48, -0.49),
                    new AffineTransform(-0.42, 0.29, -0.38, -0.29, -0.42, 0.53),
                    new AffineTransform(-0.42, -0.29, 0.38, 0.29, -0.42, 0.53)),
            List.of(
                    new WeightedVariation(HORSESHOE, 0.55),
                    new WeightedVariation(SWIRL, 0.40),
                    new WeightedVariation(SPHERICAL, 0.05)));

    MoodPreset {
        transforms = List.copyOf(transforms);
        variations = List.copyOf(variations);
    }

    /** Преобразует имя из настроек в пресет или сообщает допустимые значения. */
    static MoodPreset fromName(String name) {
        return switch (name.strip().toLowerCase(Locale.ROOT)) {
            case "chill" -> CHILL;
            case "energy" -> ENERGY;
            case "focus" -> FOCUS;
            case "party" -> PARTY;
            default ->
                throw new IllegalArgumentException(
                        "--preset: неизвестный пресет '" + name + "', ожидается chill, energy, focus или party");
        };
    }
}
