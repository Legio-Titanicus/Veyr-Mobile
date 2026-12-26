package tessych.veyr.mobile;

import java.io.*;
import java.net.*;
import java.util.Map;
import java.util.regex.*;

/** Single producer, bounded sliding window. Only the producer performs HTTP I/O. */
final class RangeBuffer implements Closeable {
    private static final int CAPACITY=1024*1024, AHEAD=768*1024, SKIP=64*1024;
    private static final Pattern RANGE=Pattern.compile("bytes (\\d+)-(\\d+)/(\\d+)", Pattern.CASE_INSENSITIVE);
    private final URL url;
    private final Map<String,String> headers;
    private final byte[] ring=new byte[CAPACITY];
    private long first, end, wanted, length=-1;
    private boolean closed;
    private IOException failure;
    private final Thread worker;

    RangeBuffer(String address,Map<String,String> headers) throws IOException {
        url=new URL(address);
        this.headers=headers;
        worker=new Thread(this::pump,"Veyr audio");
        worker.setDaemon(true);
        worker.start();
    }

    private void check() throws IOException {
        if (closed) throw new InterruptedIOException("Source closed");
        if (failure!=null) throw failure;
    }

    private void await() throws IOException {
        try { wait(); }
        catch (InterruptedException e) {
            Thread.currentThread().interrupt();
            throw new InterruptedIOException();
        }
        check();
    }

    synchronized long size() throws IOException {
        check();
        while(length<0) await();
        return length;
    }

    synchronized int read(long pos,byte[] dst,int offset,int count) throws IOException {
        if(pos<0 || offset<0 || count<0 || offset>dst.length-count) throw new IOException("Invalid read");
        if(count==0)return 0;
        if(pos>=size())return -1;
        wanted=pos;
        notifyAll();
        while(pos<first || pos>=end) await();
        int index=(int)(pos%CAPACITY);
        int n=(int)Math.min(Math.min(count,CAPACITY-index),end-pos);
        System.arraycopy(ring,index,dst,offset,n);
        wanted=pos+n;
        notifyAll();
        return n;
    }

    private boolean seekRequired() {
        return wanted<first || wanted>end+SKIP;
    }

    private void pump(){
        byte[] block=new byte[16384];
        try {
            while(true) {
                long start;
                synchronized(this){
                    while(!closed && length>=0 && end==length && !seekRequired()) await();
                    if(closed)return;
                    if(seekRequired()) first=end=wanted;
                    start=end;
                }
                fetch(start,block);
            }
        } catch(Exception e){
            synchronized(this){
                if(!closed)failure=e instanceof IOException?(IOException)e:new IOException(e);
                notifyAll();
            }
        }
    }

    private void fetch(long start,byte[] block) throws IOException {
        HttpURLConnection conn=(HttpURLConnection)url.openConnection();
        try{
            conn.setConnectTimeout(5500);
            conn.setReadTimeout(8000);
            conn.setUseCaches(false);
            for(Map.Entry<String,String> h:headers.entrySet())conn.setRequestProperty(h.getKey(),h.getValue());
            conn.setRequestProperty("Accept-Encoding","identity");
            conn.setRequestProperty("Range","bytes="+start+"-");
            if(conn.getResponseCode()!=206)throw new IOException("Range unsupported");
            Matcher range=RANGE.matcher(String.valueOf(conn.getHeaderField("Content-Range")));
            if(!range.matches() || Long.parseLong(range.group(1))!=start)throw new IOException("Invalid range");
            long limit=Long.parseLong(range.group(2))+1, total=Long.parseLong(range.group(3));
            synchronized(this){
                if(limit<=start || limit>total || (length>=0 && total!=length))throw new IOException("Inconsistent length");
                length=total;
                notifyAll();
            }
            InputStream in=conn.getInputStream();
            while(true){
                int max;
                synchronized(this){
                    while(!closed && !seekRequired() && end-wanted>=AHEAD)await();
                    if(closed || seekRequired() || end==limit)return;
                    max=(int)Math.min(block.length,limit-end);
                }
                int n=in.read(block,0,max);
                if(n<0)throw new EOFException();
                synchronized(this){
                    if(closed || seekRequired())return;
                    int index=(int)(end%CAPACITY);
                    int part=Math.min(n,CAPACITY-index);
                    System.arraycopy(block,0,ring,index,part);
                    if(n>part)System.arraycopy(block,part,ring,0,n-part);
                    end+=n;
                    first=Math.max(first,end-CAPACITY);
                    notifyAll();
                }
            }
        }finally{conn.disconnect();}
    }

    @Override public synchronized void close(){
        closed=true;
        notifyAll();
        worker.interrupt();
    }
}
