package academy.moodcover.config;

import academy.moodcover.geometry.Variation;
import java.util.Objects;

/** Вариация и относительный вклад её координат в новую точку. */
public record WeightedVariation(Variation variation, double weight) {

    public WeightedVariation {
        Objects.requireNonNull(variation, "variation");
        if (!Double.isFinite(weight) || weight <= 0) {
            throw new IllegalArgumentException("Вес вариации должен быть положительным и конечным");
        }
    }
}
