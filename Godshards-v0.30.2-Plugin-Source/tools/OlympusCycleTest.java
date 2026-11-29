package dev.godshards;
public final class OlympusCycleTest {
    public static void main(String[] args) {
        int[] counts=new int[8];int starts=0;
        for(int p=1;p<=45;p++){
            int phase=OlympusCycle.phase(p);
            if(phase<0||phase>7)throw new AssertionError(p);
            counts[phase]++;
            if(OlympusCycle.starts(p))starts++;
            if(p>1&&phase<OlympusCycle.phase(p-1))throw new AssertionError("phase order");
        }
        for(int n:counts)if(n<5||n>6)throw new AssertionError("phase duration "+n);
        if(starts!=8||OlympusCycle.phase(0)!=0||OlympusCycle.phase(46)!=7||OlympusCycle.starts(46))throw new AssertionError("boundaries");
        System.out.println("Eight ordered phases: "+java.util.Arrays.toString(counts)+"; all phase assertions passed.");
    }
}
