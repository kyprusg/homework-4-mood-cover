package academy.moodcover.render;

import academy.moodcover.config.RenderConfig;
import academy.moodcover.config.WeightedVariation;
import academy.moodcover.geometry.Point;
import java.awt.image.BufferedImage;
import java.util.ArrayList;
import java.util.List;
import java.util.random.RandomGenerator;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

/** Выполняет Chaos Game в одном потоке и передаёт попадания в гистограмму. */
public final class FlameRenderer {

    private static final Logger LOG = LoggerFactory.getLogger(FlameRenderer.class);
    private static final int PROGRESS_MIN_ITERATIONS = 10000;
    private static final int PROGRESS_PARTS = 4;
    private static final int WARMUP_ITERATIONS = 20;
    private static final double START_RADIUS = 1.0;
    private static final double VIEW_RADIUS = 1.15;

    /** Генерирует изображение из конфига и переданного генератора случайных чисел. */
    public BufferedImage render(RenderConfig config, RandomGenerator random) {
        var histogram = new PixelHistogram(config.width(), config.height());
        var variations = normalizedVariations(config.variations());
        var affines = config.affines();
        double scale = Math.min(config.width(), config.height()) / (2 * VIEW_RADIUS);
        Point point = randomPoint(random);

        // Первая часть траектории зависит от стартовой точки и не рисуется.
        int iterations = config.iterationCount();
        int progressStep = (iterations - 1) / PROGRESS_PARTS + 1;
        for (int i = -WARMUP_ITERATIONS; i < iterations; i++) {
            logProgress(i, iterations, progressStep);
            var affine = affines.get(random.nextInt(affines.size()));
            point = applyVariations(affine.transform().apply(point), variations);
            if (!point.isFinite()) {
                point = randomPoint(random);
                continue;
            }

            if (i >= 0) {
                int x = (int) Math.floor(config.width() / 2.0 + point.x() * scale);
                int y = (int) Math.floor(config.height() / 2.0 - point.y() * scale);
                histogram.hit(x, y, affine.color());
            }
        }

        return histogram.toImage();
    }

    /** В длинных запусках сообщает примерно о каждой четверти выполненной работы. */
    private static void logProgress(int completed, int total, int step) {
        if (total >= PROGRESS_MIN_ITERATIONS && completed > 0 && completed % step == 0) {
            LOG.info("Рендер: {} из {} итераций", completed, total);
        }
    }

    /** Выбирает стартовую точку в квадрате вокруг начала координат. */
    private static Point randomPoint(RandomGenerator random) {
        return new Point(
                random.nextDouble(-START_RADIUS, START_RADIUS), random.nextDouble(-START_RADIUS, START_RADIUS));
    }

    /** Приводит веса к сумме около единицы. Деление на максимум защищает промежуточную сумму от переполнения. */
    private static List<WeightedVariation> normalizedVariations(List<WeightedVariation> variations) {
        double maxWeight = 0;
        for (var variation : variations) {
            maxWeight = Math.max(maxWeight, variation.weight());
        }

        double sum = 0;
        for (var variation : variations) {
            sum += variation.weight() / maxWeight;
        }

        var normalized = new ArrayList<WeightedVariation>(variations.size());
        for (var variation : variations) {
            double weight = (variation.weight() / maxWeight) / sum;
            if (weight > 0) {
                normalized.add(new WeightedVariation(variation.variation(), weight));
            }
        }
        return normalized;
    }

    /** Смешивает результаты вариаций, применённых к одной аффинно преобразованной точке. */
    private static Point applyVariations(Point point, List<WeightedVariation> variations) {
        double x = 0;
        double y = 0;
        for (var variation : variations) {
            var transformed = variation.variation().apply(point);
            x += transformed.x() * variation.weight();
            y += transformed.y() * variation.weight();
        }
        return new Point(x, y);
    }
}
