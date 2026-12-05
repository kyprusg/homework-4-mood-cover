package academy.moodcover.config;

import java.util.List;

/** Настройки рендера, проверенные до выделения буфера и генерации точек. */
public record RenderConfig(
        int width, int height, int iterationCount, List<ColoredAffine> affines, List<WeightedVariation> variations) {

    public RenderConfig {
        if (width <= 0 || height <= 0 || iterationCount <= 0) {
            throw new IllegalArgumentException("width, height и iterations должны быть положительными");
        }
        if (width > Integer.MAX_VALUE / height) {
            throw new IllegalArgumentException("Число пикселей не помещается в буфер");
        }
        affines = List.copyOf(affines);
        variations = List.copyOf(variations);
        if (affines.isEmpty() || variations.isEmpty()) {
            throw new IllegalArgumentException("Списки аффинных преобразований и вариаций должны быть непустыми");
        }
    }
}
