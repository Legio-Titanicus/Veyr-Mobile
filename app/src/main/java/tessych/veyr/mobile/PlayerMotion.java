package tessych.veyr.mobile;

import android.animation.*;
import android.graphics.*;
import android.view.*;
import android.view.animation.Interpolator;
import android.view.animation.PathInterpolator;
import android.view.animation.OvershootInterpolator;

/** Motion shared by the player, the small dock and the collection pages. */
final class PlayerMotion {
    static final Interpolator EASE=new PathInterpolator(.18f,.85f,.26f,1f);
    private static final Interpolator FLOW=new PathInterpolator(.32f,.04f,.26f,1f);

    static void enter(View v,float dy,int delay){
        v.setAlpha(0f);v.setTranslationY(dy);
        v.animate().alpha(1).translationY(0).setInterpolator(EASE)
            .setStartDelay(delay).setDuration(340).start();
    }
    static void settle(View view){
        view.animate().translationY(0).translationX(0).scaleX(1).scaleY(1)
            .setStartDelay(0).setInterpolator(new OvershootInterpolator(.72f)).setDuration(290).start();
    }
    static void pop(View view){
        view.animate().cancel();
        view.setScaleX(.72f);view.setScaleY(.72f);
        view.animate().scaleX(1).scaleY(1).setStartDelay(0)
            .setInterpolator(new OvershootInterpolator(2f)).setDuration(320).start();
    }

    static RectF bounds(View view){
        if(view==null||view.getWidth()==0||!view.isShown())return null;
        int[] xy=new int[2];view.getLocationInWindow(xy);
        return new RectF(xy[0],xy[1],xy[0]+view.getWidth()*view.getScaleX(),xy[1]+view.getHeight()*view.getScaleY());
    }

    static void move(ViewGroup host,View target,RectF start,Bitmap art,boolean expanding,
                     boolean playing,float angle){
        if(target==null||start==null||art==null||art.isRecycled())return;
        host.getViewTreeObserver().addOnPreDrawListener(new ViewTreeObserver.OnPreDrawListener(){
            public boolean onPreDraw(){
                host.getViewTreeObserver().removeOnPreDrawListener(this);
                RectF end=bounds(target);
                if(end==null||!target.isAttachedToWindow())return true;
                int[] xy=new int[2];host.getLocationInWindow(xy);
                start.offset(-xy[0],-xy[1]);end.offset(-xy[0],-xy[1]);
                Flight flight=new Flight(host,art,start,end,expanding,playing,angle);
                flight.layout(0,0,host.getWidth(),host.getHeight());
                host.getOverlay().add(flight);
                target.animate().cancel();target.setAlpha(0);
                ValueAnimator animator=ValueAnimator.ofFloat(0f,1f);
                animator.setDuration(expanding?455:420);animator.setInterpolator(FLOW);
                animator.addUpdateListener(a->{
                    if(!target.isAttachedToWindow()){a.cancel();return;}
                    flight.phase=(float)a.getAnimatedValue();flight.invalidate();
                });
                animator.addListener(new AnimatorListenerAdapter(){
                    public void onAnimationEnd(Animator a){target.setAlpha(1);host.getOverlay().remove(flight);}
                });
                animator.start();
                return true;
            }
        });
    }

    private static final class Flight extends View{
        final RectF start,end;
        final boolean expanding,playing;
        final float angle;
        final Paint p=new Paint(Paint.ANTI_ALIAS_FLAG|Paint.FILTER_BITMAP_FLAG);
        final Matrix matrix=new Matrix();
        final BitmapShader shader;
        final Bitmap art;
        final Path shape=new Path();
        float phase;
        Flight(ViewGroup host,Bitmap image,RectF a,RectF b,boolean expand,boolean play,float rotation){
            super(host.getContext());
            start=a;end=b;art=image;expanding=expand;playing=play;angle=rotation;
            shader=new BitmapShader(art,Shader.TileMode.CLAMP,Shader.TileMode.CLAMP);
            p.setShader(shader);
        }
        protected void onDraw(Canvas canvas){
            float t=phase;
            float cx=start.centerX()+(end.centerX()-start.centerX())*t;
            float cy=start.centerY()+(end.centerY()-start.centerY())*t;
            float side=start.width()+(end.width()-start.width())*t;
            float f=expanding?t:1-t;
            shape.rewind();
            for(int i=0;i<192;i++){
                double a=i*Math.PI/96,x=Math.cos(a),y=Math.sin(a);
                double small=.5/Math.pow(x*x*x*x+y*y*y*y,.25);
                double full=CookieProfile.radius(a,angle+(expanding?t*.084:0),playing?1:0);
                float radius=(float)(side*(small+(full-small)*f));
                float px=cx+radius*(float)x,py=cy+radius*(float)y;
                if(i==0)shape.moveTo(px,py);else shape.lineTo(px,py);
            }
            shape.close();
            float scale=side/Math.min(art.getWidth(),art.getHeight());
            matrix.setScale(scale,scale);
            matrix.postTranslate(cx-art.getWidth()*scale/2,cy-art.getHeight()*scale/2);
            shader.setLocalMatrix(matrix);
            canvas.drawPath(shape,p);
        }
    }
}
