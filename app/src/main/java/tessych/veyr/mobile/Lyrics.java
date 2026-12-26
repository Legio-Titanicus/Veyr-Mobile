package tessych.veyr.mobile;

import java.io.*;
import java.net.*;
import java.util.*;
import java.util.regex.*;
import org.json.*;

final class Lyrics {
    static final class Line {
        final int time;
        final String text;
        Line(int time,String text){this.time=time;this.text=text;}
    }
    private static final Pattern TIME=Pattern.compile("\\[(\\d{1,3}):(\\d{2})(?:[.:](\\d{1,3}))?\\]");
    final List<Line> lines=new ArrayList<>();
    final boolean synced;
    String message=I18n.text("Текст не найден","Lyrics not found");

    Lyrics(String timed,String plain){
        for(String row:timed.split("\\r?\\n")){
            Matcher m=TIME.matcher(row);
            String text=m.replaceAll("").trim();
            m.reset();
            while(m.find() && lines.size()<1500){
                int ms=Integer.parseInt(((m.group(3)==null?"":m.group(3))+"000").substring(0,3));
                lines.add(new Line(Integer.parseInt(m.group(1))*60000+Integer.parseInt(m.group(2))*1000+ms,
                        text.isEmpty()?"♪":text));
            }
        }
        synced=!lines.isEmpty();
        if(synced) Collections.sort(lines,(a,b)->Integer.compare(a.time,b.time));
        else if(!plain.trim().isEmpty()) lines.add(new Line(0,plain.trim()));
    }

    static boolean canSeek(int target,int duration){
        return target>=0 && duration>0 && target<duration-1000;
    }

    int active(int ms){
        int lo=0,hi=lines.size();
        while(lo<hi){
            int mid=(lo+hi)/2;
            if(lines.get(mid).time<=ms)lo=mid+1;else hi=mid;
        }
        return lo-1;
    }

    private static JSONArray search(String query)throws Exception{
        HttpURLConnection c=(HttpURLConnection)new URL("https://lrclib.net/api/search?"+query).openConnection();
        c.setRequestProperty("User-Agent","Veyr Android/0.3.7");
        c.setConnectTimeout(4500);
        c.setReadTimeout(5500);
        try(Reader r=new InputStreamReader(c.getInputStream(),"UTF-8")){
            StringBuilder data=new StringBuilder();
            char[] buf=new char[4096];
            for(int n;(n=r.read(buf))!=-1;){
                if(data.length()+n>2000000)throw new IOException();
                data.append(buf,0,n);
            }
            return new JSONArray(data.toString());
        }finally{c.disconnect();}
    }

    static Lyrics find(String title,String artist,long duration)throws Exception{
        title=title.replaceFirst("(?i)\\.(mp3|flac|wav|ogg|m4a|opus)$","")
                .replaceAll("(?i)[(\\[]\\s*(official|lyrics|prod\\.|audio|video|клип)[^)]*?[)\\]]","").trim();
        String[] pair=title.split(" +[-–—] +",2);
        if(pair.length==2){artist=pair[0];title=pair[1];}
        artist=artist.replaceFirst("(?i) - Topic$","").trim();
        Lyrics empty=new Lyrics("","");
        if(title.isEmpty())return empty;
        String q="track_name="+URLEncoder.encode(title,"UTF-8");
        JSONArray hits=search(q+(artist.isEmpty()?"":"&artist_name="+URLEncoder.encode(artist,"UTF-8")));
        if(hits.length()==0&&!artist.isEmpty()&&!Thread.currentThread().isInterrupted())hits=search(q);
        double best=Double.MAX_VALUE;
        JSONObject match=null;
        for(int i=0;i<hits.length();i++){
            JSONObject h=hits.getJSONObject(i);
            double diff=duration<=0?0:Math.abs(h.optDouble("duration",0)-duration/1000.0);
            boolean same=h.optString("artistName").equalsIgnoreCase(artist);
            if(diff>6 || (!same && duration<=0&&!artist.isEmpty()))continue;
            double score=diff+(same?0:5)+(title.equalsIgnoreCase(h.optString("trackName"))?0:8)
                    +(h.isNull("syncedLyrics")?2:0);
            if(score<best){match=h;best=score;}
        }
        if(match==null)return empty;
        if(match.optBoolean("instrumental")){empty.message=I18n.text("Инструментальный трек","Instrumental track");return empty;}
        return new Lyrics(match.isNull("syncedLyrics")?"":match.optString("syncedLyrics"),
                match.isNull("plainLyrics")?"":match.optString("plainLyrics"));
    }
}
