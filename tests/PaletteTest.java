package tessych.veyr.mobile;

import java.util.Arrays;

public final class PaletteTest {
    static void assertTrue(boolean value,String description) {
        if(!value)throw new AssertionError(description);
    }
    static void check(ArtworkPalette p) {
        assertTrue(ArtworkPalette.contrast(p.text,p.surface)>=4.5,"primary text");
        assertTrue(ArtworkPalette.contrast(p.muted,p.surface)>=4.5,"secondary text");
        assertTrue(ArtworkPalette.contrast(p.text,p.elevated)>=4.5,"elevated text");
        assertTrue(ArtworkPalette.contrast(p.onAccent,p.accent)>=4.5,"primary control");
        assertTrue(ArtworkPalette.contrast(p.accent,p.surface)>=3.0,"active icon");
    }
    public static void main(String[] args) {
        check(ArtworkPalette.veyr());
        for(int i=0;i<3600;i++){
            double a=i*Math.PI/1800;
            double r=CookieProfile.radius(a,0,1);
            assertTrue(r>.42&&r<.501,"cookie radius bounds");
            assertTrue(Math.abs(CookieProfile.radius(a,1,0)-.5)<1e-9,"paused circle");
            assertTrue(Math.abs(r-CookieProfile.radius(a+Math.PI/6,0,1))<1e-9,"12-lobe symmetry");
            assertTrue(Math.abs(r-CookieProfile.radius(a+1,1,1))<1e-9,"rotation");
        }
        int[] pixels=new int[1600];
        for(int i=0;i<360;i++) {
            Arrays.fill(pixels,ArtworkPalette.hsl(i,.8,.55));
            check(ArtworkPalette.fromPixels(pixels));
        }
        Arrays.fill(pixels,0xfff64738);int red=ArtworkPalette.fromPixels(pixels).accent;
        Arrays.fill(pixels,0xff128eff);int blue=ArtworkPalette.fromPixels(pixels).accent;
        assertTrue(red!=blue,"independent artwork hues");
        Arrays.fill(pixels,0xff555555);
        assertTrue(ArtworkPalette.fromPixels(pixels).accent==ArtworkPalette.veyr().accent,"monochrome fallback");
        Arrays.fill(pixels,0x00ff0000);
        assertTrue(ArtworkPalette.fromPixels(pixels).accent==ArtworkPalette.veyr().accent,"transparent fallback");
        System.out.println("PASS: 360 artwork hues, contrast, fallback; 3600 cookie radius, symmetry and rotation cases.");
    }
}
