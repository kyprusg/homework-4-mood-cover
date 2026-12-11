package academy.moodcover.render;

import java.awt.Color;
import java.awt.image.BufferedImage;

/** Накапливает число попаданий и суммы каналов цвета для каждого пикселя. */
final class PixelHistogram {

    private final int width;
    private final int height;
    private final int[] hits;
    private final long[] red;
    private final long[] green;
    private final long[] blue;
    private int maxHits;

    PixelHistogram(int width, int height) {
        this.width = width;
        this.height = height;
        int pixelCount = width * height;
        hits = new int[pixelCount];
        red = new long[pixelCount];
        green = new long[pixelCount];
        blue = new long[pixelCount];
    }

    /** Учитывает попадание в пределах холста и запоминает максимальную частоту. */
    void hit(int x, int y, Color color) {
        if (x < 0 || x >= width || y < 0 || y >= height) {
            return;
        }

        int index = y * width + x;
        hits[index]++;
        maxHits = Math.max(maxHits, hits[index]);
        red[index] += color.getRed();
        green[index] += color.getGreen();
        blue[index] += color.getBlue();
    }

    /** Складывает счётчики и суммы каналов до вычисления средней яркости и цвета. */
    void merge(PixelHistogram other) {
        if (width != other.width || height != other.height) {
            throw new IllegalArgumentException("Размеры гистограмм должны совпадать");
        }
        for (int index = 0; index < hits.length; index++) {
            hits[index] += other.hits[index];
            red[index] += other.red[index];
            green[index] += other.green[index];
            blue[index] += other.blue[index];
            maxHits = Math.max(maxHits, hits[index]);
        }
    }

    /** Выводит средний цвет пикселя с яркостью, зависящей от частоты попаданий. */
    BufferedImage toImage() {
        var image = new BufferedImage(width, height, BufferedImage.TYPE_INT_RGB);
        double maxDensity = Math.log1p(maxHits);
        for (int index = 0; index < hits.length; index++) {
            if (hits[index] == 0) {
                continue;
            }

            double brightness = Math.log1p(hits[index]) / maxDensity;
            int r = colorChannel(red[index], hits[index], brightness);
            int g = colorChannel(green[index], hits[index], brightness);
            int b = colorChannel(blue[index], hits[index], brightness);
            image.setRGB(index % width, index / width, new Color(r, g, b).getRGB());
        }
        return image;
    }

    /** Умножает среднее значение цветового канала на яркость пикселя. */
    private static int colorChannel(long sum, int count, double brightness) {
        return (int) Math.round((double) sum / count * brightness);
    }
}
