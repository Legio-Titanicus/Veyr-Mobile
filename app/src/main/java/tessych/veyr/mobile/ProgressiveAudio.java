package tessych.veyr.mobile;

import android.media.MediaDataSource;
import java.io.IOException;
import java.util.Map;

final class ProgressiveAudio extends MediaDataSource {
    private final RangeBuffer buffer;
    ProgressiveAudio(String url,Map<String,String> headers) throws IOException {
        buffer=new RangeBuffer(url,headers);
    }
    @Override public long getSize() throws IOException { return buffer.size(); }
    @Override public int readAt(long pos,byte[] data,int offset,int size) throws IOException {
        return buffer.read(pos,data,offset,size);
    }
    @Override public void close(){buffer.close();}
}
