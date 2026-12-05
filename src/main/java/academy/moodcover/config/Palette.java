package academy.moodcover.config;

import java.awt.Color;
import java.util.Locale;

/** Наборы цветов, которые циклически назначаются аффинным картам. */
enum Palette {
    WARM(0xFF5748, 0xFFA742, 0xFFDA91),
    COLD(0x3779FF, 0x43D3E9, 0x99A5FF),
    NEON(0xFF30B1, 0x33FFBF, 0xC8FF27),
    PASTEL(0xFBBFD4, 0xB4DAF7, 0xC7ECCE),
    MONO(0x606060, 0xA8A8A8, 0xF0F0F0);

    private static final int COLORS_PER_PALETTE = 3;

    private final int first;
    private final int second;
    private final int third;

    Palette(int first, int second, int third) {
        this.first = first;
        this.second = second;
        this.third = third;
    }

    /** Возвращает цвет по индексу карты, начиная палитру заново после последнего цвета. */
    Color colorAt(int index) {
        int rgb =
                switch (index % COLORS_PER_PALETTE) {
                    case 0 -> first;
                    case 1 -> second;
                    default -> third;
                };
        return new Color(rgb);
    }

    /** Преобразует имя из настроек в палитру или сообщает допустимые значения. */
    static Palette fromName(String name) {
        try {
            return valueOf(name.strip().toUpperCase(Locale.ROOT));
        } catch (IllegalArgumentException e) {
            throw new IllegalArgumentException(
                    "--palette: неизвестная палитра '" + name + "', ожидается warm, cold, neon, pastel или mono", e);
        }
    }
}
