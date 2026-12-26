package tessych.veyr.mobile;
public class DragLimitTest {
    public static void main(String[] args){
        for(float cap:new float[]{16,20,28,32,48,84}){
            float prev=0;
            for(int i=0;i<10000;i++){
                float pos=DragLimit.offset(i,cap);
                assert pos>=prev&&pos<=cap&&pos==-DragLimit.offset(-i,cap);
                assert pos-prev<=.381f;
                prev=pos;
            }
        }
        System.out.println("PASS: short and long drag resistance, bounds and symmetry");
    }
}
