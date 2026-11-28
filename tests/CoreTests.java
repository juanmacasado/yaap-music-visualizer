// SPDX-License-Identifier: GPL-3.0-only
import dev.yaap.musicenhancer.core.*;
import java.util.*;

public final class CoreTests {
    static int assertions;
    static void check(boolean ok,String message) {assertions++;if(!ok)throw new AssertionError(message);}
    static void zeros(float[] a,String message) {for(float v:a)check(v==0,message);}
    public static void main(String[] args) {
        Options defaults=new Options(Map.of());
        check(!defaults.art && !defaults.pulse,"both features default OFF");
        check(TargetPolicy.isSupportedFamily(37, "OnePlus/yaap_waffle/waffle:17/a/b:user/release-keys"), "YAAP waffle");
        check(TargetPolicy.isSupportedFamily(38, "OnePlus/yaap_waffle_gapps/waffle:18/new/date:user/release-keys"), "OTA and flavor independent");
        check(!TargetPolicy.isSupportedFamily(37, "OnePlus/lineage_waffle/waffle:17/a/b:user/release-keys"), "other ROM");
        check(!TargetPolicy.isSupportedFamily(37, "OnePlus/yaap_waffle/other:17/a/b:user/release-keys"), "other device");
        check(!TargetPolicy.isSupportedFamily(34, "OnePlus/yaap_waffle/waffle:14/a/b:user/release-keys"), "older Android excluded");
        Options bounded=new Options(Map.of("art",true,"blur",999,"dim",-1,"bars",999,"gainPercent",Integer.MAX_VALUE,"fps",0,"color",0x00334455));
        check(bounded.art,"typed enable");check(bounded.blur==100 && bounded.dim==0,"filter bounds");
        check(bounded.bars==96 && bounded.gain==4f && bounded.fps==10,"FFT bounds");
        check(bounded.color==0xff334455,"opaque manual color");
        Options malformed=new Options(Map.of("art","true","pulse",1,"bars","32","dim",Float.NaN));
        check(!malformed.art && !malformed.pulse && malformed.bars==32 && malformed.dim==45,"invalid types fail safe");
        check(!VisibilityPolicy.mayPrepare(defaults, true, false), "OFF does not prepare effects");
        check(!VisibilityPolicy.mayPrepare(malformed, true, false), "malformed config stays passive");
        check(VisibilityPolicy.mayPrepare(bounded, true, false), "art may prepare for primary user");
        check(VisibilityPolicy.mayPrepare(new Options(Map.of("pulse", true)), true, false), "Pulse may prepare independently");
        check(!VisibilityPolicy.mayPrepare(bounded, false, false), "unknown/non-primary user cannot prepare");
        check(!VisibilityPolicy.mayPrepare(bounded, true, true), "user switch stays blocked even after primary user returns");
        check(VisibilityPolicy.validSensorBounds(0,1440,3168,1440,3168,610,2243,830,2463), "observed sensor geometry");
        check(!VisibilityPolicy.validSensorBounds(1,1440,3168,1440,3168,610,2243,830,2463), "rotated sensor coordinates");
        check(!VisibilityPolicy.validSensorBounds(0,1440,3168,1080,2376,610,2243,830,2463), "resolution changed");
        check(!VisibilityPolicy.validSensorBounds(0,1440,3168,1440,3168,610,2243,610,2463), "empty sensor coordinates");
        check(!VisibilityPolicy.validSensorBounds(0,1440,3168,1440,3168,610,2243,1441,2463), "sensor extends outside display");
        zeros(FftBands.compute(new byte[1024],44100000,32,1),"silence");
        byte[] dc=new byte[1024];dc[0]=127;dc[1]=-128;
        zeros(FftBands.compute(dc,44100000,32,1),"DC/Nyquist excluded");
        byte[] tone=new byte[1024];tone[2*23]=-128;tone[2*23+1]=127;
        float[] spectrum=FftBands.compute(tone,44100000,32,1);
        int peaks=0;for(float v:spectrum) {check(Float.isFinite(v) && v>=0 && v<=1,"finite normalized FFT");if(v>0)peaks++;}
        check(peaks>0 && peaks<=3,"localized signed 990Hz peak");
        byte[] positive=new byte[1024],negative=new byte[1024];positive[46]=80;positive[47]=40;negative[46]=-80;negative[47]=-40;
        check(Arrays.equals(FftBands.compute(positive,48000000,32,1),FftBands.compute(negative,48000000,32,1)),"signed FFT symmetry");
        for(int count:new int[]{8,16,32,64,96})for(int rate:new int[]{8000000,44100000,48000000,192000000}) {
            byte[] random=new byte[1024];new Random(count+rate).nextBytes(random);
            float[] result=FftBands.compute(random,rate,count,Float.NaN);
            check(result.length==count,"requested bands");for(float v:result)check(Float.isFinite(v) && v>=0 && v<=1,"bounds across rates");
        }
        zeros(FftBands.compute(null,44100000,32,1),"null frame");
        zeros(FftBands.compute(new byte[17],44100000,32,1),"odd frame");
        zeros(FftBands.compute(tone,0,32,1),"bad sample rate");
        zeros(FftBands.compute(tone,1000,32,1),"sample rate too low");
        boolean rejected=false;try {FftBands.compute(tone,44100000,0,1);}catch(IllegalArgumentException e){rejected=true;}
        check(rejected,"reject invalid bands");
        fftEdges();
        retryGate();
        lockscreenPrivacy();
        System.out.println("PASS: "+assertions+" assertions (policy, config, privacy, retries, real FFT input format)");
    }

    static void fftEdges() {
        // Visualizer captures are at most 1024 bytes here; every band must read bins of its own.
        for(int count=8;count<=96;count++)for(int rate:new int[]{44100000,48000000,96000000,192000000}) {
            int[] edges=FftBands.edges(1024,rate,count);
            check(edges!=null && edges.length==count+1,"edges for every band");
            check(edges[0]>=1 && edges[count]<=512,"edges skip DC and Nyquist");
            for(int i=0;i<count;i++)check(edges[i]<edges[i+1],"band "+i+" of "+count+" at "+rate+" has its own bins");
        }
        // A single bin lights exactly one band, including the lowest ones.
        for(int bin=1;bin<40;bin++) {
            byte[] tone=new byte[1024];tone[2*bin]=100;
            int lit=0;for(float v:FftBands.compute(tone,48000000,96,1))if(v>0)lit++;
            check(lit<=1,"bin "+bin+" maps to one band");
        }
        // Short frames still produce bounded output, even when bands must share the top bin.
        int[] tight=FftBands.edges(64,48000000,96);
        check(tight!=null,"short frame mapped");
        for(int i=0;i<96;i++)check(tight[i]<=tight[i+1] && tight[i+1]<=32,"short frame edges stay ordered");
        byte[] random=new byte[64];new Random(7).nextBytes(random);
        for(float v:FftBands.compute(random,tight,1))check(Float.isFinite(v) && v>=0 && v<=1,"short frame bounds");
        zeros(FftBands.compute(new byte[32],FftBands.edges(1024,48000000,32),1),"frame shorter than edges");
    }

    static void retryGate() {
        RetryGate gate=new RetryGate(30000);
        check(gate.allows(0),"first attempt allowed right after boot");
        gate.fail(1000);
        check(!gate.allows(1000) && !gate.allows(30999),"retry waits after a failure");
        check(gate.allows(31000),"retry allowed after the delay");
        gate.fail(40000);
        check(!gate.allows(41000),"a new failure restarts the delay");
    }

    static void lockscreenPrivacy() {
        LockscreenPrivacy open=new LockscreenPrivacy(true,true,true,false,false);
        check(open.mayShowMedia() && open.mayShowArtwork(),"default settings allow both");
        check(!LockscreenPrivacy.HIDDEN.mayShowMedia() && !LockscreenPrivacy.HIDDEN.mayShowArtwork(),"unreadable settings fail closed");
        check(!new LockscreenPrivacy(false,true,true,false,false).mayShowMedia(),"no lock screen notifications");
        check(!new LockscreenPrivacy(true,true,false,false,false).mayShowMedia(),"media hidden on lock screen");
        check(!new LockscreenPrivacy(true,true,true,true,false).mayShowMedia(),"admin hides notifications");
        LockscreenPrivacy redacted=new LockscreenPrivacy(true,false,true,false,false);
        check(redacted.mayShowMedia() && !redacted.mayShowArtwork(),"sensitive content hidden keeps Pulse but not artwork");
        check(!new LockscreenPrivacy(true,true,true,false,true).mayShowArtwork(),"admin redacts notifications");
    }
}
