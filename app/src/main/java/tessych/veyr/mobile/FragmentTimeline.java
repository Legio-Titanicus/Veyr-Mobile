package tessych.veyr.mobile;

import java.io.IOException;
import java.nio.ByteBuffer;

/** Rebase audio-only ISO BMFF fragments when opening a VOD stream mid-track. */
final class FragmentTimeline {
    private long origin=-1;
    private int timescale;

    private static int box(ByteBuffer b,int from,int end,int type) throws IOException {
        while(from<=end-8){
            int size=b.getInt(from);
            if(size<8||size>end-from)throw new IOException("Invalid MP4 box");
            if(b.getInt(from+4)==type)return from;
            from+=size;
        }
        return -1;
    }

    private static int child(ByteBuffer b,int parent,int type)throws IOException{
        int p=box(b,parent+8,parent+b.getInt(parent),type);
        if(p<0)throw new IOException("Missing MP4 box");
        return p;
    }

    void init(byte[] data)throws IOException{
        ByteBuffer b=ByteBuffer.wrap(data);
        int moov=box(b,0,data.length,0x6d6f6f76);
        if(moov<0)throw new IOException("Missing moov");
        int mdhd=child(b,child(b,child(b,moov,0x7472616b),0x6d646961),0x6d646864);
        timescale=b.getInt(mdhd+(b.get(mdhd+8)==1?28:20));
        if(timescale<=0)throw new IOException("Invalid timescale");
    }

    // Each input is a fresh private buffer. Preserve byte positions for the data offsets.
    void rebase(byte[] data,int skipMs,boolean first)throws IOException{
        ByteBuffer b=ByteBuffer.wrap(data);
        int sidx=box(b,0,data.length,0x73696478);
        if(sidx>=0)b.putInt(sidx+4,0x66726565); // stale seek index -> free
        for(int pos=0;pos<data.length;){
            int moof=box(b,pos,data.length,0x6d6f6f66);
            if(moof<0)break;
            int traf=child(b,moof,0x74726166);
            int tfdt=child(b,traf,0x74666474);
            boolean wide=b.get(tfdt+8)==1;
            long base=wide?b.getLong(tfdt+12):Integer.toUnsignedLong(b.getInt(tfdt+12));
            if(first && origin<0){
                long skipped=trim(b,moof,traf,skipMs*(long)timescale/1000);
                origin=base+skipped;
                base+=skipped;
            }
            if(origin<0)throw new IOException("Missing start fragment");
            long delta=Math.max(0,base-origin);
            if(wide)b.putLong(tfdt+12,delta);else b.putInt(tfdt+12,(int)delta);
            pos=moof+b.getInt(moof);
        }
    }

    private static long trim(ByteBuffer b,int moof,int traf,long ticks)throws IOException{
        if(ticks<=0)return 0;
        int tfhd=child(b,traf,0x74666864),run=child(b,traf,0x7472756e);
        int defaults=b.getInt(tfhd+8), flags=b.getInt(run+8);
        if((defaults&1)!=0||(flags&1)==0)return 0;
        int at=tfhd+16+((defaults&2)!=0?4:0);
        int duration=(defaults&8)!=0?b.getInt(at):0;
        if((defaults&8)!=0)at+=4;
        int size=(defaults&16)!=0?b.getInt(at):0;
        int count=b.getInt(run+12),stride=4*Integer.bitCount(flags&0xf00);
        int table=run+20+((flags&4)!=0?4:0);
        if(count<=0||count>100000||table+stride*count>run+b.getInt(run))
            throw new IOException("Invalid sample table");
        long time=0,offset=b.getInt(run+16);
        int n=0;
        for(;n<count-1;n++){
            int p=table+stride*n;
            int dt=(flags&0x100)!=0?b.getInt(p):duration;
            int bytes=(flags&0x200)!=0?b.getInt(p+((flags&0x100)!=0?4:0)):size;
            if(dt<=0||bytes<=0||time+dt>ticks)break;
            offset+=bytes;
            time+=dt;
        }
        if(offset<0||moof+offset>=b.capacity())throw new IOException("Invalid audio offset");
        if(n>0){
            System.arraycopy(b.array(),table+stride*n,b.array(),table,stride*(count-n));
            b.putInt(run+12,count-n);
            b.putInt(run+16,(int)offset);
        }
        return time;
    }
}
