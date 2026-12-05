package academy.moodcover.image;

import java.awt.image.BufferedImage;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import javax.imageio.ImageIO;

/** Проверяет имя файла и сохраняет готовое изображение в PNG через ImageIO. */
public final class PngWriter {

    private PngWriter() {}

    /** Проверяет расширение до того, как CLI начнёт рендер. */
    public static void validateOutput(Path output) {
        var name = output.getFileName();
        if (name == null || !name.toString().endsWith(".png")) {
            throw new IllegalArgumentException("Путь вывода должен заканчиваться на .png");
        }
    }

    /** Записывает PNG и закрывает поток при успехе и при ошибке. */
    public static void write(BufferedImage image, Path output) throws IOException {
        validateOutput(output);
        try (var stream = Files.newOutputStream(output)) {
            if (!ImageIO.write(image, "png", stream)) {
                throw new IOException("В JVM отсутствует кодировщик PNG");
            }
        }
    }
}
