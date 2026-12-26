package tessych.veyr.mobile;

import android.media.MediaDataSource;
import java.io.*;
import java.net.*;
import java.util.*;
import java.util.regex.*;

/** Present a finite EXT-X-MAP playlist to Android's fragmented MP4 extractor. */
final class FragmentAudio extends MediaDataSource {
    private final List<URL> parts=new ArrayList<>();
    private final List<Long> offsets=new ArrayList<>();
    private final Map<String,String> headers;
    private final LinkedHashMap<Integer,byte[]> cache=new LinkedHashMap<Integer,byte[]>(8,.75f,true){
        protected boolean removeEldestEntry(Map.Entry<Integer,byte[]> e){return size()>5;}
    };
    private volatile boolean closed;
    private volatile long length=-1;
    final long duration;
    final int startMs,skipMs;
    private final List<Integer> starts=new ArrayList<>();
    private final List<URL> all;
    private final FragmentTimeline timeline=new FragmentTimeline();

    private FragmentAudio(FragmentAudio source,int target){
        headers=source.headers;
        duration=source.duration;
        all=source.all;
        starts.addAll(source.starts);
        int i=Collections.binarySearch(starts,target);
        if(i<0)i=Math.max(0,-i-2);
        startMs=target;
        skipMs=target-starts.get(i);
        parts.add(all.get(0));
        parts.addAll(all.subList(i+1,all.size()));
        offsets.add(0L);
    }

    FragmentAudio startingAt(int target){return new FragmentAudio(this,target);}


    FragmentAudio(String address,Map<String,String> headers) throws IOException {
        this.headers=headers;
        URL base=new URL(address);
        String playlist=new String(load(base),"UTF-8");
        Pattern map=Pattern.compile("URI=\"([^\"]+)\"");
        double seconds=0;
        for(String raw:playlist.split("\n")){
            String line=raw.trim();
            if(line.startsWith("#EXT-X-MAP:")){
                Matcher m=map.matcher(line);
                if(!m.find() || !parts.isEmpty())throw new IOException("Invalid initialization segment");
                parts.add(new URL(base,m.group(1)));
            }else if(line.startsWith("#EXTINF:")){
                starts.add((int)Math.round(seconds*1000));
                seconds+=Double.parseDouble(line.substring(8).split(",")[0]);
            }else if(line.startsWith("#EXT-X-KEY") || line.contains("BYTERANGE")){
                throw new IOException("Unsupported playlist");
            }else if(!line.isEmpty() && !line.startsWith("#")){
                if(parts.isEmpty())throw new IOException("Missing initialization segment");
                parts.add(new URL(base,line));
            }
        }
        if(parts.size()<2 || !playlist.contains("#EXT-X-ENDLIST"))throw new IOException("Expected VOD");
        duration=Math.round(seconds*1000);
        if(starts.size()!=parts.size()-1||duration<=0)throw new IOException("Invalid segment times");
        startMs=skipMs=0;
        all=parts;
        offsets.add(0L);
    }

    private byte[] load(URL url) throws IOException {
        if(closed || !"https".equals(url.getProtocol()))throw new IOException();
        HttpURLConnection c=(HttpURLConnection)url.openConnection();
        try{
            c.setConnectTimeout(6000);
            c.setReadTimeout(8000);
            for(Map.Entry<String,String> h:headers.entrySet())c.setRequestProperty(h.getKey(),h.getValue());
            try(InputStream in=c.getInputStream()){
                ByteArrayOutputStream out=new ByteArrayOutputStream();
                byte[] block=new byte[16384];
                int n;
                while((n=in.read(block))!=-1){
                    if(closed || out.size()+n>4194304)throw new IOException();
                    out.write(block,0,n);
                }
                if(out.size()==0)throw new EOFException();
                return out.toByteArray();
            }
        }finally{c.disconnect();}
    }

    private byte[] part(int index) throws IOException {
        byte[] bytes=cache.get(index);
        if(bytes==null){
            bytes=load(parts.get(index));
            if(startMs>0){
                try{
                    if(index==0)timeline.init(bytes);
                    else timeline.rebase(bytes,skipMs,index==1);
                }catch(RuntimeException e){throw new IOException("Invalid audio fragment",e);}
            }
            cache.put(index,bytes);
        }
        if(offsets.size()==index+1){
            offsets.add(offsets.get(index)+bytes.length);
            if(index+1==parts.size())length=offsets.get(index+1);
        }
        return bytes;
    }

    @Override public synchronized int readAt(long pos,byte[] data,int offset,int count) throws IOException {
        if(closed || pos<0)throw new IOException();
        if(count==0)return 0;
        while(pos>=offsets.get(offsets.size()-1)){
            int next=offsets.size()-1;
            if(next==parts.size())return -1;
            part(next);
        }
        int index=Collections.binarySearch(offsets,pos);
        if(index<0)index=-index-2;
        byte[] bytes=part(index);
        int start=(int)(pos-offsets.get(index));
        int n=Math.min(count,bytes.length-start);
        System.arraycopy(bytes,start,data,offset,n);
        return n;
    }
    @Override public long getSize(){return length;}
    @Override public void close(){closed=true;}
}
