package tessych.veyr.mobile;

// Coefficients from Linux Veyr MaterialShapeData.js / MediaArtSurface.qml.
final class CookieProfile {
    static final double[] TERMS = {0.468980170460, 0.022477932158, -0.001295268718, -0.001001893511};
    static double radius(double angle,double spin,double morph) {
        double a=(angle-spin)*12;
        double cookie=TERMS[0]+TERMS[1]*Math.cos(a)+TERMS[2]*Math.cos(2*a)+TERMS[3]*Math.cos(3*a);
        return .5+(cookie-.5)*morph;
    }
}
