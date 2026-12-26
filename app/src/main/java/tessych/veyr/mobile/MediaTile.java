package tessych.veyr.mobile;

import android.content.Context;
import android.graphics.*;
import android.os.Build;

/** Static MediaSession artwork. System UI owns the transport layout and crops. */
final class MediaTile {
    private Bitmap source,tile;
    private int lastAccent,lastSurface;
    private static final int SIDE=320;

    static ArtworkPalette palette(Context context,int theme,ArtworkPalette art){
        if(theme==0&&art!=null)return art;
        if(theme==1&&Build.VERSION.SDK_INT>=31){
            return new ArtworkPalette(context.getColor(android.R.color.system_neutral1_900),
                    context.getColor(android.R.color.system_neutral1_800),
                    context.getColor(android.R.color.system_neutral2_700),
                    context.getColor(android.R.color.system_accent1_200),
                    context.getColor(android.R.color.system_accent1_900),
                    context.getColor(android.R.color.system_neutral1_50),
                    context.getColor(android.R.color.system_neutral2_200));
        }
        return ArtworkPalette.veyr();
    }

    Bitmap render(Context context,Bitmap art,ArtworkPalette palette){
        if(tile!=null&&source==art&&lastAccent==palette.accent&&lastSurface==palette.surface)return tile;
        source=art;lastAccent=palette.accent;lastSurface=palette.surface;
        tile=Bitmap.createBitmap(SIDE,SIDE,Bitmap.Config.ARGB_8888);
        Canvas c=new Canvas(tile);
        Paint p=new Paint(Paint.ANTI_ALIAS_FLAG|Paint.FILTER_BITMAP_FLAG);
        p.setShader(new LinearGradient(0,SIDE,SIDE,0,palette.background,palette.elevated,Shader.TileMode.CLAMP));
        c.drawPaint(p);
        p.setShader(null);
        if(art!=null){
            Bitmap tiny=Bitmap.createScaledBitmap(art,10,10,true);
            p.setAlpha(95);
            c.drawBitmap(tiny,null,new Rect(0,0,SIDE,SIDE),p);
            p.setAlpha(255);
        }
        float mid=SIDE/2f;
        Path mask=new Path();
        for(int i=0;i<288;i++){
            double a=i*Math.PI/144;
            double r=CookieProfile.radius(a,0,1)*SIDE*.91;
            float x=mid+(float)(r*Math.cos(a)),y=mid+(float)(r*Math.sin(a));
            if(i==0)mask.moveTo(x,y);else mask.lineTo(x,y);
        }
        mask.close();
        p.setColor(palette.accent);
        p.setStyle(Paint.Style.STROKE);p.setStrokeWidth(7);
        c.drawPath(mask,p);
        p.setStyle(Paint.Style.FILL);
        if(art==null){
            p.setColor(palette.onAccent);c.drawPath(mask,p);
            p.setColor(palette.accent);
            p.setTypeface(Typeface.createFromAsset(context.getAssets(),"fonts/symbols-filled.ttf"));
            p.setTextAlign(Paint.Align.CENTER);p.setTextSize(134);
            c.drawText("\ue405",mid,mid-(p.ascent()+p.descent())/2,p);
        }else{
            BitmapShader texture=new BitmapShader(art,Shader.TileMode.CLAMP,Shader.TileMode.CLAMP);
            float scale=SIDE*.91f/Math.min(art.getWidth(),art.getHeight());
            Matrix m=new Matrix();m.setScale(scale,scale);
            m.postTranslate(mid-art.getWidth()*scale/2,mid-art.getHeight()*scale/2);
            texture.setLocalMatrix(m);p.setShader(texture);c.drawPath(mask,p);
        }
        return tile;
    }
}
