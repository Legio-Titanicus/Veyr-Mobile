package tessych.veyr.mobile;

public final class LyricsTest {
    public static void main(String[] args){
        assert Lyrics.canSeek(15000,60000) && !Lyrics.canSeek(60000,60000) && !Lyrics.canSeek(59999,60000) && !Lyrics.canSeek(0,-1);
        Lyrics l=new Lyrics("[ar:Test]\n[01:03.123]C\n[00:01.5][00:03.25]A\n[00:04]","B");
        assert l.synced && l.lines.size()==4;
        assert l.active(1499)==-1 && l.active(1500)==0;
        assert l.active(3249)==0 && l.active(3250)==1;
        assert l.lines.get(1).text.equals("A");
        assert l.active(4000)==2 && l.active(63123)==3;
        assert l.active(1900)==0;
        Lyrics plain=new Lyrics("","A\nB");
        assert !plain.synced && plain.lines.get(0).text.equals("A\nB");
        assert new Lyrics("","").lines.isEmpty();
        System.out.println("PASS: timestamps, repeated lines, seeking, plain and empty text");
    }
}
