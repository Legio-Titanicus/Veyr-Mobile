package tessych.veyr.mobile;

import android.content.*;
import android.graphics.*;
import android.media.MediaMetadataRetriever;
import android.net.Uri;
import android.os.*;
import android.util.LruCache;
import android.widget.ImageView;
import java.io.*;
import java.util.*;
import java.util.concurrent.*;
import tessych.veyr.mobile.PlaybackService.Track;

/** Small, bounded thumbnails. Both network and file work stay off the UI thread. */
final class Covers {
    final Context context;
    final Handler ui=new Handler(Looper.getMainLooper());
    final ExecutorService workers=Executors.newFixedThreadPool(3);
    final LruCache<String,Bitmap> memory=new LruCache<String,Bitmap>(12*1024*1024){
        protected int sizeOf(String key,Bitmap b){return b.getByteCount();}
    };
    final Map<String,List<ImageView>> waiting=new HashMap<>();
    final Map<String,Long> failures=new HashMap<>();
    final File folder;
    Covers(Context c){
        context=c.getApplicationContext();
        folder=new File(context.getCacheDir(),"thumbs");
        workers.execute(()->{
            folder.mkdirs();
            File[] files=folder.listFiles();
            if(files!=null&&files.length>450){
                Arrays.sort(files,Comparator.comparingLong(File::lastModified));
                for(int i=0;i<files.length-400;i++)files[i].delete();
            }
        });
    }
    static File thumbnailFile(File cache,String key){
        return new File(new File(cache,"thumbs"),UUID.nameUUIDFromBytes(
                key.getBytes(java.nio.charset.StandardCharsets.UTF_8))+".jpg");
    }
    static File offlineArt(Context c,Uri uri){
        return new File(c.getFilesDir(),"offline-"+UUID.nameUUIDFromBytes(
                uri.toString().getBytes(java.nio.charset.StandardCharsets.UTF_8))+".jpg");
    }

    void close(){workers.shutdownNow();waiting.clear();memory.evictAll();}
    void bind(ImageView view,Track t,Uri custom){
        String key=custom!=null?"image:"+custom:t.uri.toString();
        view.setTag(key);
        Bitmap hit=memory.get(key);
        if(hit!=null){view.setImageBitmap(hit);return;}
        Long failed=failures.get(key);
        if(failed!=null&&SystemClock.uptimeMillis()-failed<60000)return;
        List<ImageView> pending=waiting.get(key);
        if(pending!=null){pending.add(view);return;}
        List<ImageView> views=new ArrayList<>();views.add(view);waiting.put(key,views);
        workers.execute(()->{
            Bitmap image=null;
            try{
                folder.mkdirs();
                File f=thumbnailFile(context.getCacheDir(),key);
                if(custom==null){
                    File saved=offlineArt(context,t.uri);
                    if(saved.isFile())image=BitmapFactory.decodeFile(saved.getPath());
                }
                if(image==null&&f.isFile())image=BitmapFactory.decodeFile(f.getPath());
                if(image==null){
                    byte[] bytes=null;
                    if(custom==null){
                        if(Online.supported(t.uri)){
                            String url=Online.youtubeCover(t.uri);
                            if(url.isEmpty())url=t.preview;
                            if(url.startsWith("https://"))bytes=Online.cover(url);
                        }else{
                            MediaMetadataRetriever r=new MediaMetadataRetriever();
                            try{r.setDataSource(context,t.uri);bytes=r.getEmbeddedPicture();}
                            finally{r.release();}
                        }
                    }
                    if(bytes!=null||custom!=null){
                        BitmapFactory.Options opt=new BitmapFactory.Options();
                        opt.inJustDecodeBounds=true;decode(custom,bytes,opt);
                        opt.inJustDecodeBounds=false;opt.inSampleSize=1;
                        while(Math.max(opt.outWidth,opt.outHeight)/opt.inSampleSize>640)opt.inSampleSize*=2;
                        image=decode(custom,bytes,opt);
                        if(image!=null){
                            try(FileOutputStream out=new FileOutputStream(f)){image.compress(Bitmap.CompressFormat.JPEG,87,out);}
                        }
                    }
                }
            }catch(Exception|OutOfMemoryError ignored){}
            Bitmap ready=image;
            ui.post(()->{
                List<ImageView> targets=waiting.remove(key);
                if(targets==null)return;
                if(ready==null){failures.put(key,SystemClock.uptimeMillis());return;}
                memory.put(key,ready);
                for(ImageView v:targets)if(key.equals(v.getTag())){
                    v.setImageBitmap(ready);
                    if(v.isShown()) {v.setAlpha(.25f);v.animate().alpha(1f).setDuration(200).start();}
                }
            });
        });
    }
    private Bitmap decode(Uri uri,byte[] data,BitmapFactory.Options options)throws IOException{
        if(uri==null)return BitmapFactory.decodeByteArray(data,0,data.length,options);
        try(InputStream in=context.getContentResolver().openInputStream(uri)){
            return BitmapFactory.decodeStream(in,null,options);
        }
    }
}
