package academy.moodcover.config;

import academy.moodcover.geometry.AffineTransform;
import java.awt.Color;
import java.util.Objects;

/** Аффинное преобразование и цвет, которым оно помечает попадание в пиксель. */
public record ColoredAffine(AffineTransform transform, Color color) {

    public ColoredAffine {
        Objects.requireNonNull(transform, "transform");
        Objects.requireNonNull(color, "color");
    }
}
