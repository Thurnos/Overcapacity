package overcapacity;
import com.elevatorsim.core.*;
import com.elevatorsim.dispatch.*;
public class EngineIntegrationTest {
    static void check(boolean b,String m){if(!b)throw new AssertionError(m);}
    static void step(Game g,double t){for(int i=0;i<Math.round(t*50);i++)g.tick(.02);}
    public static void main(String[] args){
        Game g=new Game(15,300,false);g.spawnClock=10000;
        var e=g.engine.building().elevators().get(0);g.queues.get(0).add(new Game.Passenger(1,0,9,Game.Type.WORKER,1));g.send(0,0);step(g,.2);
        check(e.riders().size()==1,"native car boarded passenger");check(e.stopsSnapshot().carCalls().contains(9),"native route has rider destination");step(g,2);check(e.position()>0&&e.position()<9,"native interpolated movement");check(g.cars.get(0).position==e.position(),"UI mirrors native position");
        g.queues.get(4).add(new Game.Passenger(2,4,8,Game.Type.WORKER,1));g.assign(2,0);g.express(0);step(g,6);check(g.delivered==1,"express reaches rider destination");check(g.queues.get(4).size()==1,"express skips intermediate pickup");step(g,12);check(g.delivered==2,"deferred hall call serviced");
        Game h=new Game(16,300,false);h.spawnClock=10000;h.hold(0);step(h,.2);h.queues.get(0).add(new Game.Passenger(3,0,3,Game.Type.WORKER,1));step(h,.2);check(h.engine.building().elevators().get(0).load()==1,"boarding while doors held");check(h.cars.get(0).position==0,"held car stationary");h.hold(0);step(h,5);check(h.delivered==1,"release resumes native route");
        Game c=new Game(21,300,false);c.spawnClock=10000;for(int i=0;i<10;i++)c.queues.get(0).add(new Game.Passenger(100+i,0,6,Game.Type.MOVER,1));c.send(0,0);step(c,.3);check(c.cars.get(0).riders.size()==3,"native boarding enforces 12 cells");check(c.cars.get(0).weight()==480,"native weight projection");check(c.engine.building().waitingCount(new HallCall(0,Direction.UP))==7,"remaining native queue");
        Game q=new Game(42,90,true,25,1,50,true);for(var car:q.cars)car.auto=true;q.costUnlocked=true;q.parkingUnlocked=true;int picked=0;for(int i=0;i<70000&&!q.ended;i++){q.tick(.02);if(!q.offers.isEmpty()){int j=q.offers.indexOf(Game.Upgrade.CAR);q.pick(j>=0?j:0);for(var car:q.cars)car.auto=true;picked++;}if(q.breakRoom){q.augments.add(Game.Augment.JAZZ);q.augments.add(Game.Augment.FREIGHT);q.nextDay();}for(var car:q.cars){check(car.position>=-1e-8&&car.position<=24+1e-8,"native car bounded");check(car.weight()<=q.maxWeight()&&q.space(car)<=q.maxCells(),"native capacity invariant");}}
        check(q.ended&&q.day==5&&q.won,"HQ full week");check(q.delivered>0&&picked==15,"HQ score and upgrade cycle");check(q.achievements.contains("Contract complete"),"week achievement");System.out.println("PASS: native LOOK route, position, express, hold/board, capacity, Corporate HQ week, metrics and achievements. Delivered="+q.delivered+", reputation="+q.reputation+", tips="+q.tips);
    }
}
