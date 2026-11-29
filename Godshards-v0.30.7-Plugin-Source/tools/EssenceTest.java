package dev.godshards;
final class EssenceTest {
 static void eq(int actual,int expected){if(actual!=expected)throw new AssertionError(actual+" != "+expected);}
 public static void main(String[] args){
  int[] limits={0,250,500,1000,1500,2000};int[] bonuses={30,30,40,40,40,50};int n=0;int[] sharp={5,5,5,6,6,8},density={1,2,2,2,3,3},wind={0,0,0,0,1,1};for(int i=0;i<limits.length;i++){eq(Essence.sharpness(limits[i]),sharp[i]);eq(Essence.density(limits[i]),density[i]);eq(Essence.windBurst(limits[i]),wind[i]);n+=3;}
  for(int i=0;i<limits.length;i++){eq(Essence.percent(limits[i]),bonuses[i]);n++;if(i>0){eq(Essence.percent(limits[i]-1),bonuses[i-1]);n++;}}
  for(int i=-10;i<=3000;i++){int p=Essence.percent(i);if(p<30||p>50)throw new AssertionError("cap");eq(Essence.resistance(i),30);eq(Essence.cap(i),Math.max(0,Math.min(2000,i)));n+=3;}
  int[] favor={0,99,100,299,300,599,600,999,1000};int[] reward={10,10,25,25,50,50,100,100,150};
  for(int i=0;i<favor.length;i++){eq(Essence.reward(favor[i],false,false),reward[i]);n++;}
  eq(Essence.reward(1000,true,false),250);eq(Essence.reward(1000,false,true),300);n+=2;
  System.out.println("Essence: "+n+" assertions passed");
 }
}
