package academy.moodcover.mandatory.mr2;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import academy.moodcover.cli.RenderCommand;
import academy.moodcover.config.JsonConfigReader;
import academy.moodcover.config.RenderOptions.AffineOption;
import academy.moodcover.config.RenderOptions.FunctionOption;
import academy.moodcover.config.RenderSettings;
import academy.moodcover.config.WeightedVariation;
import academy.moodcover.geometry.AffineTransform;
import academy.moodcover.geometry.Variation;
import java.awt.Color;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;
import picocli.CommandLine;

/** Обязательные тесты конфигурации. */
@DisplayName("MR2. Конфигурация")
class ConfigTest {

    /** Проверяет имя параметра в сообщении об ошибке. */
    @ParameterizedTest
    @ValueSource(strings = {"--width", "--height", "--iterations", "--threads"})
    @DisplayName("Значение <= 0 для \"{0}\" отклоняется")
    void nonPositiveNumbersAreRejected(String option) {
        var zero = assertThrows(IllegalArgumentException.class, () -> settings(option, "0"));
        var negative = assertThrows(IllegalArgumentException.class, () -> settings(option, "-1"));

        assertTrue(zero.getMessage().contains(option));
        assertTrue(negative.getMessage().contains(option));
    }

    /** Пустой список, переданный явно, считается ошибкой. */
    @Test
    @DisplayName("Пустой список трансформаций отклоняется")
    void emptyFunctionListIsRejected() {
        var error = assertThrows(IllegalArgumentException.class, () -> settings("--functions="));

        assertTrue(error.getMessage().contains("--functions"));
    }

    /** Проверяет сообщение с именем неизвестной вариации. */
    @Test
    @DisplayName("Неизвестная трансформация отклоняется с понятным сообщением")
    void unknownFunctionIsRejected() {
        var error = assertThrows(IllegalArgumentException.class, () -> settings("--functions", "spiral:1.0"));

        assertEquals("unknown transformation: spiral", error.getMessage());
    }

    /** Проверяет путь к результату до запуска рендера. */
    @Test
    @DisplayName("Файл вывода без расширения .png отклоняется")
    void outputWithoutPngExtensionIsRejected() {
        var error = assertThrows(IllegalArgumentException.class, () -> settings("--output", "cover.jpg"));

        assertTrue(error.getMessage().contains(".png"));
    }

    /** Проверяет чтение настроек и сохранение пропущенных параметров. */
    @Test
    @DisplayName("Параметры читаются из JSON-конфига")
    void parametersAreReadFromJson(@TempDir Path directory) throws IOException {
        var path = Files.writeString(directory.resolve("cover.json"), """
            {
              "width": 640,
              "height": 400,
              "iterations": 12000,
              "seed": 42,
              "threads": 2,
              "output": "cover.png",
              "preset": "focus",
              "functions": [{"name": "swirl", "weight": 1.5}],
              "affineParams": [{"a": 0.5, "b": 0, "c": 0, "d": 0, "e": 0.5, "f": 0}]
            }
            """);

        var options = JsonConfigReader.read(path);

        assertEquals(640, options.width());
        assertEquals(400, options.height());
        assertEquals(12000, options.iterations());
        assertEquals(42L, options.seed());
        assertEquals(2, options.threads());
        assertEquals("cover.png", options.output());
        assertEquals("focus", options.preset());
        assertNull(options.palette());
        assertEquals(List.of(new FunctionOption("swirl", 1.5)), options.functions());
        assertEquals(List.of(new AffineOption(0.5, 0, 0, 0, 0.5, 0)), options.affineParams());
    }

    /** Проверяет, что ошибка разбора указывает на проблемный конфиг. */
    @Test
    @DisplayName("Невалидный JSON отклоняется")
    void invalidJsonIsRejected(@TempDir Path directory) throws IOException {
        var path = Files.writeString(directory.resolve("broken.json"), "{ \"width\": ");

        var error = assertThrows(IOException.class, () -> JsonConfigReader.read(path));
        assertTrue(error.getMessage().contains("Некорректный JSON-конфиг"));
        assertTrue(error.getMessage().contains("broken.json"));
    }

    /** Проверяет, что указанная ширина сохраняется, а пропуски заполняются. */
    @Test
    @DisplayName("Пропущенные в конфиге поля заполняются значениями по умолчанию")
    void defaultsFillTheGaps(@TempDir Path directory) throws IOException {
        var path = Files.writeString(directory.resolve("cover.json"), "{\"width\":640}");

        var settings = settings("--config", path.toString());

        assertEquals(640, settings.config().width());
        assertEquals(1080, settings.config().height());
        assertEquals(2500, settings.config().iterationCount());
        assertEquals(5L, settings.seed());
        assertEquals(1, settings.threads());
        assertEquals(Path.of("result.png"), settings.output());
        assertEquals(4, settings.config().variations().size());
        assertEquals(3, settings.config().affines().size());
    }

    /** Проверяет приоритет CLI и сохранение остальных значений из JSON. */
    @Test
    @DisplayName("CLI важнее конфига: JSON threads=2 плюс --threads 4 дают 4")
    void cliOverridesJson(@TempDir Path directory) throws IOException {
        var path = Files.writeString(directory.resolve("cover.json"), "{\"threads\":2,\"width\":640}");

        var fromJson = settings("--config", path.toString());
        var overridden = settings("--config", path.toString(), "--threads", "4");

        assertEquals(2, fromJson.threads());
        assertEquals(4, overridden.threads());
        assertEquals(640, overridden.config().width());
    }

    /** Проверяет, что явно заданные в CLI списки целиком заменяют списки из JSON. */
    @Test
    @DisplayName("CLI заменяет списки вариаций и аффинных карт из JSON")
    void cliOverridesLists(@TempDir Path directory) throws IOException {
        var path = Files.writeString(directory.resolve("cover.json"), """
            {
              "functions": [{"name": "horseshoe", "weight": 0.8}],
              "affineParams": [{"a": 0.8, "b": 0, "c": 0, "d": 0, "e": 0.8, "f": 0}]
            }
            """);

        var settings =
                settings("--config", path.toString(), "--functions", "swirl:1.0", "--affine-params=0.5,0,-0.2,0,0.5,0");

        assertEquals(
                List.of(new WeightedVariation(Variation.SWIRL, 1.0)),
                settings.config().variations());
        assertEquals(
                new AffineTransform(0.5, 0, -0.2, 0, 0.5, 0),
                settings.config().affines().getFirst().transform());
    }

    /** Проверяет параметры каждого встроенного настроения. */
    @Test
    @DisplayName("У пресетов свои размеры, веса и число итераций")
    void presetsProvideDifferentDefaults() throws IOException {
        var chill = settings("--preset", "chill").config();
        var energy = settings("--preset", "energy").config();
        var focus = settings("--preset", "focus").config();
        var party = settings("--preset", "party").config();

        assertEquals(
                List.of(1920, 1600, 1280, 1080), List.of(chill.width(), energy.width(), focus.width(), party.width()));
        assertEquals(
                List.of(2500, 60000, 45000, 80000),
                List.of(
                        chill.iterationCount(),
                        energy.iterationCount(),
                        focus.iterationCount(),
                        party.iterationCount()));
        assertEquals(
                List.of(Variation.SWIRL, Variation.HORSESHOE),
                energy.variations().stream().map(WeightedVariation::variation).toList());
        assertEquals(4, party.affines().size());
    }

    /** Проверяет, что CLI может переопределить и пресет, и палитру из JSON. */
    @Test
    @DisplayName("CLI переопределяет пресет и палитру, явная высота остаётся из JSON")
    void cliOverridesPresetAndPaletteFromJson(@TempDir Path directory) throws IOException {
        var path = Files.writeString(
                directory.resolve("cover.json"), "{\"preset\":\"focus\",\"palette\":\"pastel\",\"height\":720}");

        var fromJson = settings("--config", path.toString()).config();
        var fromCli = settings("--config", path.toString(), "--preset", "energy", "--palette", "mono")
                .config();

        assertEquals(1280, fromJson.width());
        assertEquals(new Color(251, 191, 212), fromJson.affines().getFirst().color());
        assertEquals(1600, fromCli.width());
        assertEquals(720, fromCli.height());
        assertEquals(new Color(96, 96, 96), fromCli.affines().getFirst().color());
    }

    /** Проверяет применение собственной палитры к геометрии выбранного пресета. */
    @Test
    @DisplayName("Палитра меняет цвета карт, сохраняя их коэффициенты")
    void paletteChangesOnlyColors() throws IOException {
        var fromPreset = settings("--preset", "energy").config();
        var recolored = settings("--preset", "energy", "--palette", "cold").config();

        var original = fromPreset.affines().getFirst();
        var changed = recolored.affines().getFirst();
        assertEquals(new Color(255, 48, 177), original.color());
        assertEquals(new Color(55, 121, 255), changed.color());
        assertEquals(original.transform(), changed.transform());
        assertEquals(fromPreset.variations(), recolored.variations());
    }

    /** Проверяет имя параметра и введённое значение в ошибке. */
    @ParameterizedTest
    @ValueSource(strings = {"--preset", "--palette"})
    @DisplayName("Неизвестный вариант для {0} отклоняется")
    void unknownMoodOptionIsRejected(String option) {
        var error = assertThrows(IllegalArgumentException.class, () -> settings(option, "unknown"));

        assertTrue(error.getMessage().contains(option));
        assertTrue(error.getMessage().contains("unknown"));
    }

    /** Разбирает аргументы через тот же picocli, который используется в Main. */
    private static RenderSettings settings(String... args) throws IOException {
        var command = new RenderCommand();
        new CommandLine(command).parseArgs(args);
        return command.resolveSettings();
    }
}
