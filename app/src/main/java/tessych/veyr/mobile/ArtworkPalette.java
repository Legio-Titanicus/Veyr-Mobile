package tessych.veyr.mobile;

/** Small, platform-independent tonal palette generator for sampled artwork. */
final class ArtworkPalette {
    final int background, surface, elevated, accent, onAccent, text, muted;

    ArtworkPalette(int background, int surface, int elevated, int accent, int onAccent, int text, int muted) {
        this.background = background;
        this.surface = surface;
        this.elevated = elevated;
        this.accent = accent;
        this.onAccent = onAccent;
        this.text = text;
        this.muted = muted;
    }

    static ArtworkPalette veyr() {
        return new ArtworkPalette(0xff141218, 0xff2b292f, 0xff36343a,
                0xffd0bcff, 0xff381e72, 0xffe6e0e9, 0xffcac4cf);
    }

    static ArtworkPalette fromPixels(int[] pixels) {
        double[] weights = new double[36], x = new double[36], y = new double[36];
        for (int pixel : pixels) {
            if ((pixel >>> 24) < 128) continue;
            double r = ((pixel >> 16) & 255) / 255.0, g = ((pixel >> 8) & 255) / 255.0, b = (pixel & 255) / 255.0;
            double max = Math.max(r, Math.max(g, b)), min = Math.min(r, Math.min(g, b));
            double delta = max - min, saturation = max == 0 ? 0 : delta / max;
            if (delta < 0.08 || saturation < 0.18 || max < 0.16) continue;
            double hue = (max == r ? (g-b)/delta : max == g ? (b-r)/delta+2 : (r-g)/delta+4) * 60;
            hue = (hue + 360) % 360;
            int bin = (int)(hue / 10);
            double weight = saturation * delta * (0.6 + max);
            weights[bin] += weight;
            x[bin] += Math.cos(Math.toRadians(hue)) * weight;
            y[bin] += Math.sin(Math.toRadians(hue)) * weight;
        }
        int best = 0;
        double score = 0;
        for (int i = 0; i < 36; i++) {
            double w = weights[i] + 0.65 * (weights[(i+35)%36] + weights[(i+1)%36]);
            if (w > score) { score = w; best = i; }
        }
        if (score <= 0) return veyr();
        int a = (best+35)%36, b = (best+1)%36;
        double hue = (Math.toDegrees(Math.atan2(y[best]+y[a]+y[b], x[best]+x[a]+x[b]))+360)%360;
        return new ArtworkPalette(hsl(hue, .16, .085), hsl(hue, .17, .14), hsl(hue, .22, .25),
                hsl(hue, .65, .79), hsl(hue, .42, .13), hsl(hue, .23, .96), hsl(hue, .16, .78));
    }

    static int hsl(double h, double s, double l) {
        double c = (1 - Math.abs(2*l-1))*s, p = h/60.0, x = c*(1-Math.abs(p%2-1));
        double r=0,g=0,b=0;
        if (p<1) { r=c; g=x; } else if (p<2) { r=x; g=c; } else if (p<3) { g=c; b=x; }
        else if (p<4) { g=x; b=c; } else if (p<5) { r=x; b=c; } else { r=c; b=x; }
        double m=l-c/2;
        return 0xff000000 | ((int)Math.round((r+m)*255)<<16) | ((int)Math.round((g+m)*255)<<8) | (int)Math.round((b+m)*255);
    }

    static double contrast(int a, int b) {
        double x=luminance(a), y=luminance(b);
        return (Math.max(x,y)+.05)/(Math.min(x,y)+.05);
    }

    private static double luminance(int color) {
        return .2126*linear((color>>16)&255)+.7152*linear((color>>8)&255)+.0722*linear(color&255);
    }

    private static double linear(int component) {
        double c=component/255.0;
        return c<=.04045 ? c/12.92 : Math.pow((c+.055)/1.055,2.4);
    }
}
