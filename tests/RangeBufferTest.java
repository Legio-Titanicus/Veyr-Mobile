package tessych.veyr.mobile;

import com.sun.net.httpserver.HttpServer;
import java.io.*;
import java.net.*;
import java.util.*;
import java.util.concurrent.*;
import java.util.concurrent.atomic.AtomicInteger;

public final class RangeBufferTest {
    static final byte[] data=new byte[4100133];
    static final AtomicInteger requests=new AtomicInteger();

    static void verify(RangeBuffer buffer,int position,int length) throws IOException {
        byte[] actual=new byte[length+2];
        int total=0;
        while(total<length){
            int n=buffer.read(position+total,actual,1+total,length-total);
            if(n<=0)throw new AssertionError("Short read");
            total+=n;
        }
        for(int i=0;i<length;i++)if(actual[i+1]!=data[position+i])
            throw new AssertionError("Mismatch at "+(position+i));
    }

    public static void main(String[] args) throws Exception {
        new Random(17).nextBytes(data);
        HttpServer server=HttpServer.create(new InetSocketAddress("127.0.0.1",0),0);
        ExecutorService workers=Executors.newCachedThreadPool();
        CountDownLatch started=new CountDownLatch(1),release=new CountDownLatch(1);
        server.setExecutor(workers);
        server.createContext("/",x->{
            int pos=Integer.parseInt(x.getRequestHeaders().getFirst("Range").split("[=-]")[1]);
            String path=x.getRequestURI().getPath();
            requests.incrementAndGet();
            try{
                if("/wait".equals(path)){
                    started.countDown();
                    try{release.await(3,TimeUnit.SECONDS);}catch(InterruptedException ignored){}
                }
                String range="bytes "+(pos+("/invalid".equals(path)?1:0))+"-"+(data.length-1)+"/"+data.length;
                x.getResponseHeaders().set("Content-Range",range);
                x.sendResponseHeaders("/plain".equals(path)?200:206,data.length-pos);
                try(OutputStream out=x.getResponseBody()){out.write(data,pos,data.length-pos);}
            }catch(IOException ignored){}finally{x.close();}
        });
        server.start();
        String url="http://127.0.0.1:"+server.getAddress().getPort();
        try{
            try(RangeBuffer buffer=new RangeBuffer(url+"/test",Collections.emptyMap())){
                if(buffer.size()!=data.length)throw new AssertionError();
                verify(buffer,0,1500000);
                verify(buffer,1499900,64);
                if(requests.get()!=1)throw new AssertionError("Extra connection");
                verify(buffer,3990000,110133);
                if(buffer.read(data.length,new byte[1],0,1)!=-1)throw new AssertionError();
                verify(buffer,120,98000);
                verify(buffer,2000000,1000);
                verify(buffer,8192,16384);
            }
            for(String path:new String[]{"/invalid","/plain"}){
                try(RangeBuffer buffer=new RangeBuffer(url+path,Collections.emptyMap())){
                    try{buffer.size();throw new AssertionError("Invalid response accepted");}
                    catch(IOException expected){}
                }
            }
            RangeBuffer pending=new RangeBuffer(url+"/wait",Collections.emptyMap());
            Future<Long> f=workers.submit(pending::size);
            if(!started.await(2,TimeUnit.SECONDS))throw new AssertionError();
            pending.close();
            try{f.get(1,TimeUnit.SECONDS);throw new AssertionError();}
            catch(ExecutionException expected){if(!(expected.getCause() instanceof IOException))throw expected;}
            System.out.println("PASS: sequential reads, ring wrap, seeks, EOF, invalid ranges, cancellation");
        }finally{release.countDown();server.stop(0);workers.shutdownNow();}
    }
}
