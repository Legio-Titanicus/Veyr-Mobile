package tessych.veyr.mobile;
import java.nio.file.*;
import java.io.*;
public class FragmentTimelineTest {
    public static void main(String[] args)throws Exception{
        FragmentTimeline timeline=new FragmentTimeline();
        byte[] init=Files.readAllBytes(Paths.get("init.mp4"));
        timeline.init(init);
        try(OutputStream out=Files.newOutputStream(Paths.get("seek.mp4"))){
            out.write(init);
            for(int i=1;i<4;i++){
                byte[] bytes=Files.readAllBytes(Paths.get("sample"+i+".m4s"));
                timeline.rebase(bytes,2300,i==1);
                out.write(bytes);
            }
        }
    }
}
