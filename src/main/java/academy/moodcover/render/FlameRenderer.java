package academy.moodcover.render;

import academy.moodcover.config.RenderConfig;
import academy.moodcover.config.WeightedVariation;
import academy.moodcover.geometry.Point;
import java.awt.image.BufferedImage;
import java.util.ArrayList;
import java.util.List;
import java.util.Random;
import java.util.SplittableRandom;
import java.util.concurrent.Callable;
import java.util.concurrent.CancellationException;
import java.util.concurrent.ExecutionException;
import java.util.concurrent.Executors;
import java.util.random.RandomGenerator;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

/** Строит локальные траектории Chaos Game и собирает их попадания в изображение. */
public final class FlameRenderer {

    private static final Logger LOG = LoggerFactory.getLogger(FlameRenderer.class);
    private static final int PROGRESS_MIN_ITERATIONS = 10000;
    private static final int PROGRESS_PARTS = 4;
    private static final int WARMUP_ITERATIONS = 20;
    private static final double START_RADIUS = 1.0;
    private static final double VIEW_RADIUS = 1.15;

    /** Генерирует изображение из конфига и переданного генератора случайных чисел. */
    public BufferedImage render(RenderConfig config, RandomGenerator random) {
        return sample(config, random, config.iterationCount(), true).toImage();
    }

    /** Запускает рендер с заданными seed и числом потоков. */
    public BufferedImage render(RenderConfig config, long seed, int threads) throws InterruptedException {
        return render(config, seed, threads, true);
    }

    /** Строит обложку. Benchmark отключает сообщения внутри цикла на время замера. */
    public BufferedImage render(RenderConfig config, long seed, int threads, boolean reportProgress)
            throws InterruptedException {
        if (threads <= 0) {
            throw new IllegalArgumentException("--threads должен быть больше 0");
        }

        int workers = Math.min(threads, config.iterationCount());
        if (workers == 1) {
            try {
                return sample(config, new Random(seed), config.iterationCount(), reportProgress)
                        .toImage();
            } catch (CancellationException e) {
                throw new InterruptedException(e.getMessage());
            }
        }

        var tasks = createTasks(config, seed, workers);
        try (var executor = Executors.newFixedThreadPool(workers)) {
            var results = executor.invokeAll(tasks);
            var merged = results.getFirst().get();
            for (int i = 1; i < results.size(); i++) {
                merged.merge(results.get(i).get());
            }
            return merged.toImage();
        } catch (ExecutionException e) {
            throw new IllegalStateException("Ошибка в потоке рендера", e.getCause());
        }
    }

    /** Делит итерации без потерь и заранее назначает каждой задаче собственный генератор. */
    private static List<Callable<PixelHistogram>> createTasks(RenderConfig config, long seed, int workers) {
        var seedSource = new SplittableRandom(seed);
        var tasks = new ArrayList<Callable<PixelHistogram>>(workers);
        int base = config.iterationCount() / workers;
        int remainder = config.iterationCount() % workers;
        for (int i = 0; i < workers; i++) {
            int iterations = base + (i < remainder ? 1 : 0);
            var random = seedSource.split();
            tasks.add(() -> sample(config, random, iterations, false));
        }
        return tasks;
    }

    /** Считает независимую траекторию и записывает результат в локальную гистограмму. */
    private static PixelHistogram sample(
            RenderConfig config, RandomGenerator random, int iterations, boolean reportProgress) {
        var histogram = new PixelHistogram(config.width(), config.height());
        var variations = normalizedVariations(config.variations());
        var affines = config.affines();
        double scale = Math.min(config.width(), config.height()) / (2 * VIEW_RADIUS);
        Point point = randomPoint(random);

        // Первая часть траектории зависит от стартовой точки и не рисуется.
        int progressStep = (iterations - 1) / PROGRESS_PARTS + 1;
        for (int i = -WARMUP_ITERATIONS; i < iterations; i++) {
            if (Thread.currentThread().isInterrupted()) {
                throw new CancellationException("Рендер прерван");
            }
            if (reportProgress) {
                logProgress(i, iterations, progressStep);
            }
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

        return histogram;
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
