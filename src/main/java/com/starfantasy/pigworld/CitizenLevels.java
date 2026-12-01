package com.starfantasy.pigworld;

public final class CitizenLevels {
    private static final int[] THRESHOLDS={0,64,256,768,2048};
    public static final int MAX_XP=2048;
    private CitizenLevels(){}
    public static int level(int xp){int result=1;while(result<5&&xp>=THRESHOLDS[result])result++;return result;}
    public static int threshold(int level){return THRESHOLDS[Math.max(0,Math.min(4,level-1))];}
    public static int furnaceSpeed(int level){return 1<<(level-1);}
    public static int backpackSize(int level){return switch(level){case 2->8;case 3->12;case 4->18;case 5->27;default->6;};}
    public static int alchemyTicks(int level){return (12-2*level)*20;}
    public static int leatherTicks(int level){return (6-level)*20;}
    public static double repairPerSecond(int level,int maxDamage){return Math.min(5.0*level,maxDamage*.02*level);}
    public static int fishingWait(int level,int base){return (base*(11-level)+9)/10;}
}
