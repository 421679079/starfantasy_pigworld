package com.starfantasy.pigworld.client;

import java.util.ArrayDeque;

/** Interpolates server-timestamped poses using a monotonic client clock. */
public final class CosmosMotion {
    public record Pose(double tick,double x,double y,double z,float yaw,float pitch,float age){}
    private final ArrayDeque<Pose> history=new ArrayDeque<>();
    private static final double DELAY=4,EXTRAPOLATE=2;
    private double cursor,tickRate=20;
    private long lastClock,rateClock,rateTick;

    public void offer(long tick,double x,double y,double z,float yaw,float pitch,float age,long now){
        var last=history.peekLast();if(last!=null&&tick<=last.tick())return;
        if(last!=null){
            double distance=Math.sqrt(sq(x-last.x())+sq(y-last.y())+sq(z-last.z()));
            if(distance>128&&distance>(tick-last.tick())*8)history.clear();
        }
        if(history.isEmpty()){cursor=tick-DELAY;lastClock=rateClock=now;rateTick=tick;tickRate=20;}
        else if(now-rateClock>=1_000_000_000L){
            double observed=(tick-rateTick)*1_000_000_000D/(now-rateClock);
            tickRate=tickRate*.4+Math.max(1,Math.min(20,observed))*.6;rateClock=now;rateTick=tick;
        }
        history.addLast(new Pose(tick,x,y,z,yaw,pitch,age));
        while(history.size()>32)history.removeFirst();
    }
    public Pose sample(long now){
        var latest=history.getLast();
        double elapsed=Math.max(0,Math.min(1,(now-lastClock)/1_000_000_000D));lastClock=Math.max(lastClock,now);
        double backlog=latest.tick()-cursor,speed=backlog>DELAY+1?1.08:backlog<DELAY-1?.92:1;
        cursor=Math.min(latest.tick()+EXTRAPOLATE,cursor+elapsed*tickRate*speed);
        if(cursor<history.getFirst().tick())return history.getFirst();
        var iterator=history.iterator();Pose a=iterator.next(),b=null;
        while(iterator.hasNext()){b=iterator.next();if(b.tick()>=cursor)break;a=b;b=null;}
        if(b!=null)return blend(a,b,(cursor-a.tick())/(b.tick()-a.tick()));
        if(history.size()<2)return latest;
        var reverse=history.descendingIterator();b=reverse.next();a=reverse.next();
        return blend(a,b,1+Math.min(EXTRAPOLATE,Math.max(0,cursor-b.tick()))/(b.tick()-a.tick()));
    }
    private static Pose blend(Pose a,Pose b,double t){
        float yawDelta=((b.yaw()-a.yaw())%360+540)%360-180;
        return new Pose(a.tick()+(b.tick()-a.tick())*t,a.x()+(b.x()-a.x())*t,a.y()+(b.y()-a.y())*t,a.z()+(b.z()-a.z())*t,a.yaw()+yawDelta*(float)t,a.pitch()+(b.pitch()-a.pitch())*(float)t,a.age()+(b.age()-a.age())*(float)t);
    }
    private static double sq(double value){return value*value;}
}
