package dev.godshards;
final class Essence {
 static int cap(int n){return Math.max(0,Math.min(2000,n));}
 static int tier(int n){int[] limits={0,250,500,1000,1500,2000};int i=0;while(i<5&&n>=limits[i+1])i++;return i;}
 static int percent(int n){return new int[]{30,30,40,40,40,50}[tier(n)];}
 static int resistance(int n){return 30;}
 static int sharpness(int n){return new int[]{5,5,5,6,6,8}[tier(n)];}
 static int density(int n){return new int[]{1,2,2,2,3,3}[tier(n)];}
 static int windBurst(int n){return tier(n)>=4?1:0;}
 static String name(int n){return new String[]{"Dormant","Awakened","Ascended","Transcendent","Mythical","GodSlayer"}[tier(n)];}
 static int reward(int favor,boolean cronus,boolean chaos){if(chaos)return 300;if(cronus&&favor>=1000)return 250;return favor>=1000?150:favor>=600?100:favor>=300?50:favor>=100?25:10;}
}
