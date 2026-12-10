package overcapacity;
public class GameTest {
    static void check(boolean b,String m){if(!b)throw new AssertionError(m);}
    static void advance(Game g,double seconds){for(int i=0;i<(int)(seconds*50);i++)g.tick(.02);}
    public static void main(String[] args){
        Game g=new Game(123,300,false);g.spawnClock=10000;
        var c=g.cars.get(0);var p=new Game.Passenger(1,0,4,Game.Type.WORKER,1);g.queues.get(0).add(p);g.send(0,0);advance(g,8);check(g.delivered==1,"manual pickup and automatic dropoff");check(g.tips>0&&g.combo==1,"score");check(c.riders.isEmpty(),"unload");
        for(int i=0;i<8;i++)c.riders.add(new Game.Passenger(2+i,0,1,Game.Type.WORKER,1));check(!g.canBoard(c,new Game.Passenger(55,0,1,Game.Type.HEAVY,1)),"weight limit");c.riders.clear();for(int i=0;i<3;i++)c.riders.add(new Game.Passenger(i,0,1,Game.Type.MOVER,1));check(!g.canBoard(c,p),"space limit");c.riders.clear();
        var impatient=new Game.Passenger(99,1,2,Game.Type.WHEELCHAIR,1);impatient.patience=.1;g.queues.get(1).add(impatient);advance(g,.2);check(g.reputation==97&&g.combo==0,"failure penalty and reset");
        g.plan();check(g.planCharges==2,"plan charge");double t=g.time;advance(g,1);check(g.time-t<.26,"slow time");
        Game week=new Game(42,90,true);for(var car:week.cars)car.auto=true;int offers=0,breaks=0;for(int i=0;i<60000&&!week.ended;i++){week.tick(.02);if(!week.offers.isEmpty()){int pick=0;for(int j=0;j<3;j++)if(week.offers.get(j)==Game.Upgrade.CAR)pick=j;week.pick(pick);offers++;for(var car:week.cars)car.auto=true;}if(week.breakRoom){week.toggleAugment(Game.Augment.JAZZ);week.toggleAugment(Game.Augment.FREIGHT);week.nextDay();breaks++;}for(var car:week.cars){check(car.weight()<=week.maxWeight(),"runtime weight invariant");check(week.space(car)<=week.maxCells(),"runtime space invariant");}}
        check(week.ended,"week terminates");check(week.won&&breaks==4,"full automated week wins");check(offers==15,"three upgrade picks per day");check(week.blueprints>0,"meta progress");System.out.println("PASS: manual dispatch, capacity, patience, scoring, slow motion, 5-day run, upgrades, break rooms and rewards. Delivered="+week.delivered+", reputation="+week.reputation+", tips="+week.tips);
    }
}
