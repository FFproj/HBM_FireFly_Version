package com.fireflytech.core.api.material;

/**
 * Physical properties of a material/isotope.
 *
 * @param densityGPerCc     density in g/cm³
 * @param meltingPointC     melting point in °C
 * @param conductivityWPerMK thermal conductivity in W/(m·K)
 * @param radioactivityBqPerKg radioactivity in Bq/kg (0 for stable materials)
 */
public record MaterialProps(
    double densityGPerCc,
    double meltingPointC,
    double conductivityWPerMK,
    double radioactivityBqPerKg
) {

    public static MaterialProps of(double density, double meltingPoint, double conductivity, double radioactivity) {
        return new MaterialProps(density, meltingPoint, conductivity, radioactivity);
    }

    public static Builder builder() {
        return new Builder();
    }

    public static final class Builder {
        private double density = 1.0;
        private double meltingPoint = 1000.0;
        private double conductivity = 1.0;
        private double radioactivity = 0.0;

        public Builder density(double v) { this.density = v; return this; }
        public Builder meltingPoint(double v) { this.meltingPoint = v; return this; }
        public Builder conductivity(double v) { this.conductivity = v; return this; }
        public Builder radioactivity(double v) { this.radioactivity = v; return this; }
        public MaterialProps build() { return new MaterialProps(density, meltingPoint, conductivity, radioactivity); }
    }
}
