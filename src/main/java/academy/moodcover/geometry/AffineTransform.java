package academy.moodcover.geometry;

/** Преобразование с поворотом, масштабированием, сдвигом или их комбинацией. */
public record AffineTransform(double a, double b, double c, double d, double e, double f) {

    public AffineTransform {
        if (!Double.isFinite(a)
                || !Double.isFinite(b)
                || !Double.isFinite(c)
                || !Double.isFinite(d)
                || !Double.isFinite(e)
                || !Double.isFinite(f)) {
            throw new IllegalArgumentException("Коэффициенты аффинного преобразования должны быть конечными");
        }
    }

    /** Считает обе новые координаты из одной и той же исходной точки. */
    public Point apply(Point point) {
        double x = point.x();
        double y = point.y();
        return new Point(a * x + b * y + c, d * x + e * y + f);
    }
}
