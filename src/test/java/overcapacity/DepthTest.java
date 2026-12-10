package overcapacity;

import com.elevatorsim.core.*;
import java.nio.file.*;
import java.awt.image.BufferedImage;
import java.util.*;

public final class DepthTest {
    static void check(boolean b,String m){if(!b)throw new AssertionError(m);}
    static void advance(Game g,double t){for(int i=0;i<Math.round(t*50);i++)g.tick(.02);}
    static Game quiet(int floors){Game g=new Game(123,300,false,floors,0,0,false);g.spawnClock=100000;return g;}
    public static void main(String[] args)throws Exception {
        check(Game.Type.values().length==8&&Game.Upgrade.values().length==20&&Game.Augment.values().length==10,"catalog counts");
        Game a=quiet(25);a.send(0,20);advance(a,14);check(a.cars.get(0).position>19,"car at far end");
        a.costUnlocked=true;a.reassignUnlocked=true;a.cars.forEach(c->c.auto=true);
        var p=new Game.Passenger(20,1,7,Game.Type.WORKER,1);a.queues.get(1).add(p);a.sendDirection(0,1,true);advance(a,.2);
        HallCall call=new HallCall(1,Direction.UP);check(a.engine.building().activeCalls().get(call).id()==0,"manual call protected from reassignment");
        check(a.engine.eta(1,1,true)<a.engine.eta(0,1,true),"native ETA distinguishes nearby car");
        a.reassignUnlocked=false;advance(a,22);check(a.delivered==1,"manual order completed");
        Game b=quiet(25);b.send(0,23);advance(b,16);b.costUnlocked=true;b.cars.forEach(c->c.auto=true);b.queues.get(2).add(new Game.Passenger(21,2,8,Game.Type.WORKER,1));b.tick(.02);HallCall hc=new HallCall(2,Direction.UP);b.engine.building().assign(hc,b.engine.building().elevators().get(0));b.reassignUnlocked=true;b.tick(.02);check(b.reassignments==1&&b.engine.building().activeCalls().get(hc).id()!=0,"automatic call improved by reassignment");
        Game m=quiet(12);m.augments.add(Game.Augment.BULK);check(m.space(new Game.Passenger(1,0,3,Game.Type.MOVER,1))==3,"bulk effect");m.augments.clear();m.augments.add(Game.Augment.OVERTIME);m.deliver(m.cars.getFirst(),new Game.Passenger(2,0,3,Game.Type.WORKER,1));int doubled=m.tips;Game n=quiet(12);n.deliver(n.cars.getFirst(),new Game.Passenger(2,0,3,Game.Type.WORKER,1));check(Math.abs(doubled-2*n.tips)<=1,"overtime multiplies tips");
        Game outage=quiet(25);outage.day=5;outage.startDay();outage.spawnClock=100000;outage.time=300*600/645.0;outage.tick(.02);check(outage.cars.getFirst().outage>0,"Friday outage triggered");outage.send(0,20);double position=outage.cars.getFirst().position;advance(outage,2);check(outage.cars.getFirst().position==position,"outage freezes native elevator");
        Game hotel=new Game(42,90,true,30,1,50,true);hotel.costUnlocked=true;hotel.parkingUnlocked=true;hotel.cars.forEach(c->c.auto=true);int picks=0;boolean checkout=false;for(int i=0;i<100000&&!hotel.ended;i++){hotel.tick(.02);if(!hotel.offers.isEmpty()){int j=hotel.offers.indexOf(Game.Upgrade.CAR);hotel.pick(j>=0?j:0);hotel.cars.forEach(c->c.auto=true);picks++;}if(hotel.breakRoom){hotel.augments.add(Game.Augment.JAZZ);hotel.augments.add(Game.Augment.FREIGHT);hotel.nextDay();}if(hotel.day==5&&hotel.phase==Game.Phase.LUNCH)checkout=true;for(var c:hotel.cars){check(c.position>=-1e-8&&c.position<=29+1e-8,"hotel native bounds");check(c.weight()<=hotel.maxWeight()&&hotel.space(c)<=hotel.maxCells(),"hotel capacity");}}
        check(hotel.ended&&hotel.won&&picks==15&&checkout&&hotel.seen.contains(Game.Type.GUEST),"hotel week and checkout");
        Path temp=Files.createTempDirectory("overcapacity-profile-test");System.setProperty("overcapacity.profile",temp.resolve("profile.properties").toString());Desktop d=new Desktop(false);d.totalBlueprints=91;d.discovered.add(Game.Type.GUEST);d.perks.add("routeBasics");d.earned.add("HQ cleared");d.save();Desktop e=new Desktop(false);check(e.totalBlueprints==91&&e.discovered.contains(Game.Type.GUEST)&&e.perks.contains("routeBasics")&&e.earned.contains("HQ cleared"),"profile round trip");e.setSize(Desktop.W,Desktop.H);e.start(true,true);e.inspectFloor=0;BufferedImage img=new BufferedImage(Desktop.W,Desktop.H,BufferedImage.TYPE_INT_RGB);var graphics=img.createGraphics();e.paint(graphics);graphics.dispose();check(e.hits.size()>5,"rendered clickable inspector");
        System.out.printf("PASS: content catalog, protected manual calls, native ETA, automatic reassignment, augments, Friday outage, hotel full week, profile round trip, inspector rendering. Hotel delivered=%d, reputation=%d, tips=%d%n",hotel.delivered,hotel.reputation,hotel.tips);
    }
}
