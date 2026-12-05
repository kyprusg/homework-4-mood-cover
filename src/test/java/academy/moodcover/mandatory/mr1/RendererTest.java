package academy.moodcover.mandatory.mr1;

import static org.junit.jupiter.api.Assertions.assertArrayEquals;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import academy.moodcover.config.RenderConfig;
import academy.moodcover.config.RenderDefaults;
import academy.moodcover.config.WeightedVariation;
import academy.moodcover.geometry.AffineTransform;
import academy.moodcover.geometry.Point;
import academy.moodcover.geometry.Variation;
import academy.moodcover.render.FlameRenderer;
import academy.moodcover.support.CliRunner;
import java.awt.image.BufferedImage;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Arrays;
import java.util.List;
import java.util.Random;
import javax.imageio.ImageIO;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

/** Обязательные тесты однопоточного рендера и проверки его входных параметров. */
@DisplayName("MR1. Рендерер")
class RendererTest {

    private static final double EPSILON = 1e-12;
    private static final int WIDTH = 160;
    private static final int HEIGHT = 100;
    private static final int ITERATIONS = 6000;

    /** Проверяет обе координаты по заранее вычисленному результату. */
    @Test
    @DisplayName("Аффинное преобразование считается по формуле на известных числах")
    void affineTransformMatchesFormula() {
        var transform = new AffineTransform(2, 3, 4, -1, 4, 5);
        // x = 2*3 + 3*2 + 4 = 16, y = -3 + 4*2 + 5 = 10.
        assertPoint(16, 10, transform.apply(new Point(3, 2)));
    }

    /** Проверяет каждую вариацию на точке с известным результатом. */
    @Test
    @DisplayName("Каждая нелинейная трансформация даёт посчитанный вручную результат")
    void everyVariationMatchesExpectedPoint() {
        assertPoint(1, 0, Variation.SINUSOIDAL.apply(new Point(Math.PI / 2, Math.PI)));
        // Квадрат расстояния для (1, 2) равен 5.
        assertPoint(0.2, 0.4, Variation.SPHERICAL.apply(new Point(1, 2)));
        // Для этой точки sin(r²) = 1, cos(r²) = 0.
        double x = Math.sqrt(Math.PI / 2);
        assertPoint(x, 0, Variation.SWIRL.apply(new Point(x, 0)));
        // Расстояние для (3, 4) равно 5. Координаты равны -7/5 и 24/5.
        assertPoint(-1.4, 4.8, Variation.HORSESHOE.apply(new Point(3, 4)));

        var origin = new Point(0, 0);
        assertEquals(origin, Variation.SPHERICAL.apply(origin));
        assertEquals(origin, Variation.HORSESHOE.apply(origin));
    }

    /** Запускает CLI и проверяет декодируемый цветной PNG заданного размера. */
    @Test
    @DisplayName("PNG создаётся, не пуст и совпадает по размеру с конфигом")
    void pngIsCreatedWithConfiguredSize(@TempDir Path directory) throws IOException {
        var output = directory.resolve("cover.png");
        var result = CliRunner.run(
                "--width", Integer.toString(WIDTH),
                "--height", Integer.toString(HEIGHT),
                "--iterations", Integer.toString(ITERATIONS),
                "--seed", "42",
                "--output", output.toString());

        assertEquals(0, result.exitCode(), result::toString);
        assertTrue(Files.size(output) > 0);
        var image = ImageIO.read(output.toFile());
        assertNotNull(image);
        assertEquals(WIDTH, image.getWidth());
        assertEquals(HEIGHT, image.getHeight());
        assertTrue(Arrays.stream(pixels(image)).anyMatch(RendererTest::hasColor), "Ожидается цветной пиксель");
    }

    /** Сравнивает все пиксели двух запусков с одинаковым seed. */
    @Test
    @DisplayName("Одинаковый конфиг, seed и число потоков дают одинаковый результат")
    void sameInputsProduceSameImage() {
        var renderer = new FlameRenderer();
        var config = RenderDefaults.create(WIDTH, HEIGHT, ITERATIONS);
        assertArrayEquals(
                pixels(renderer.render(config, new Random(42))), pixels(renderer.render(config, new Random(42))));
    }

    /** Проверяет, что смена seed меняет пиксели на известном конфиге. */
    @Test
    @DisplayName("Разный seed даёт разный результат")
    void differentSeedProducesDifferentImage() {
        var renderer = new FlameRenderer();
        var config = RenderDefaults.create(WIDTH, HEIGHT, ITERATIONS);
        assertFalse(Arrays.equals(
                pixels(renderer.render(config, new Random(42))), pixels(renderer.render(config, new Random(43)))));
    }

    /** Проверяет инварианты конфигурации и весов напрямую. */
    @Test
    void rejectsInvalidRenderInputs() {
        var valid = RenderDefaults.create(WIDTH, HEIGHT, ITERATIONS);
        assertThrows(IllegalArgumentException.class, () -> RenderDefaults.create(0, HEIGHT, ITERATIONS));
        assertThrows(IllegalArgumentException.class, () -> RenderDefaults.create(WIDTH, -1, ITERATIONS));
        assertThrows(IllegalArgumentException.class, () -> RenderDefaults.create(WIDTH, HEIGHT, 0));
        assertThrows(
                IllegalArgumentException.class,
                () -> new RenderConfig(WIDTH, HEIGHT, ITERATIONS, List.of(), valid.variations()));
        assertThrows(
                IllegalArgumentException.class,
                () -> new RenderConfig(WIDTH, HEIGHT, ITERATIONS, valid.affines(), List.of()));
        assertThrows(IllegalArgumentException.class, () -> new WeightedVariation(Variation.SWIRL, 0));
        assertThrows(IllegalArgumentException.class, () -> new WeightedVariation(Variation.SWIRL, Double.NaN));
    }

    /** Проверяет, что CLI отклоняет неправильное расширение и не создаёт файл. */
    @Test
    void rejectsOutputWithoutPngExtension(@TempDir Path directory) {
        var output = directory.resolve("cover.jpg");
        var result = CliRunner.run("--output", output.toString());

        assertEquals(2, result.exitCode(), result::toString);
        assertTrue(result.stderr().contains(".png"), result::toString);
        assertFalse(Files.exists(output));
    }

    /** Сравнивает координаты с допуском для арифметики double. */
    private static void assertPoint(double x, double y, Point actual) {
        assertEquals(x, actual.x(), EPSILON);
        assertEquals(y, actual.y(), EPSILON);
    }

    /** Возвращает пиксели в порядке строк изображения. */
    private static int[] pixels(BufferedImage image) {
        int width = image.getWidth();
        return image.getRGB(0, 0, width, image.getHeight(), null, 0, width);
    }

    /** Отличает цветной пиксель от чёрного, белого и оттенков серого. */
    private static boolean hasColor(int rgb) {
        int r = (rgb >> 16) & 255;
        int g = (rgb >> 8) & 255;
        int b = rgb & 255;
        return r != g || g != b;
    }
}
