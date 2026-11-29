package dev.godshards;
final class VortexGrowth {
 static int radius(boolean ultimate,int blocks){return (ultimate?40:20)+Math.min(10,Math.max(0,blocks)/8);}
 static double power(int blocks){return 1+Math.min(.5,Math.max(0,blocks)/160.0);}
 private VortexGrowth(){}
}
