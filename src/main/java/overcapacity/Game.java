package overcapacity;

import java.util.*;
import java.util.function.Consumer;

/** Headless simulation. All times are real simulation seconds. No UI dependencies. */
public final class Game {
    public enum Type {
        WORKER, HEAVY,
        MOVER, WHEELCHAIR, EXEC, INTERVIEW, INFLUENCER, GUEST;
        public final String label; public final int kg,cells,penalty; public final double patience;
        Type(){var d=Content.entry("passengers",name());label=d.text("name");kg=d.integer("kg");cells=d.integer("cells");patience=d.integer("patience");penalty=d.integer("penalty");}
    }
    public enum Phase {
        EARLY("Early morning",0,90,.16), MORNING("Morning rush",90,135,1.05), MID("Mid-morning",135,300,.24),
        LUNCH("Lunch rush",300,360,.80), AFTERNOON("Afternoon",360,600,.28), EVENING("Evening rush",600,645,1.15);
        public final String label; public final int start,end; public final double rate;
        Phase(String l,int s,int e,double r){label=l;start=s;end=e;rate=r;}
        public boolean rush(){return this==MORNING||this==LUNCH||this==EVENING;}
    }
    public enum Upgrade {
        SPEED, DOORS,
        CABLES, WIDER,
        MUSIC, MIRROR,
        CAR, SMART,
        EXPRESS, COST, PARK, FORECAST, REASSIGN, PRIORITY, ZONE, TIP_JAR, TURBO, COUNTERWEIGHT, CHAOS_CHIP, BUFFER;
        public final String name,description,tag; Upgrade(){var e=Content.entry("upgrades",name());name=e.text("name");description=e.text("description");tag=e.text("tag");}
    }
    public enum Augment {
        JAZZ,
        FREIGHT,
        COMPRESSION,
        MOMENTUM,
        HERO, RED_CARPET, CHAOS, OVERTIME, CONCIERGE, BULK;
        public final String name,description,tag; Augment(){var e=Content.entry("augments",name());name=e.text("name");description=e.text("description");tag=e.text("tag");}
    }
    public enum EventKind { BOARD, STOP, DELIVERY, LEAVE, COMPLAINT, RUSH_START, INFO }
    public record Event(EventKind kind,String text,int car,int floor,int amount){}
    public static final class Passenger {
        public final int id,origin,destination; public final Type type; public final double initialPatience;
        public double patience,age; public int assigned=-1;
        Passenger(int id,int o,int d,Type t,double factor){this.id=id;origin=o;destination=d;type=t;initialPatience=t.patience*factor;patience=initialPatience;}
    }
    public static final class Car {
        public final int id; public double position,doors; public int target=-1, momentum; public boolean express,hold,auto; public double outage;
        public final TreeSet<Integer> stops=new TreeSet<>(); public final List<Passenger> riders=new ArrayList<>();
        Car(int id){this.id=id;}
        public int weight(){return riders.stream().mapToInt(p->p.type.kg).sum();}
        public int cells(){return riders.stream().mapToInt(p->p.type.cells).sum();}
    }
    public final int floors; public final String tower; public final EngineBridge engine; public int extraSlots, startingTips; public boolean reassignUnlocked,priorityUnlocked,zoneUnlocked; public int reassignments,stopStacks;  public final EnumSet<Type> seen=EnumSet.noneOf(Type.class); public boolean bossTriggered; public int bossCar=-1; public double rushElapsed; public boolean costUnlocked, parkingUnlocked; public final Set<String> achievements=new LinkedHashSet<>(); public int bulkyDelivered; public int maxWaitSeconds; public double sumWait; public int boardedCount;
    public final List<List<Passenger>> queues=new ArrayList<>(); public final List<Car> cars=new ArrayList<>();
    public final EnumSet<Augment> availableAugments=EnumSet.allOf(Augment.class);
    public final EnumMap<Upgrade,Integer> upgrades=new EnumMap<>(Upgrade.class); public final EnumSet<Augment> augments=EnumSet.noneOf(Augment.class);
    public final List<Consumer<Event>> listeners=new ArrayList<>(); public final Random random; public final long seed; public final double dayLength;
    public int day=1, reputation=100, tips, combo,bestCombo,delivered,lost,complaints,blueprints,planCharges=3,dayDelivered,dayLost; public double time,spawnClock,cleanTime,planRemaining;
    public boolean paused,breakRoom,ended,won,smartUnlocked,dayClosing,practice; public List<Upgrade> offers=List.of(); public String modifier="Welcome to Startup Office"; public Phase phase=Phase.EARLY;
    public long score, grossTips, spentTips; public int cashoutBlueprints, cashoutTips; public int dailyIncome, dailySpend, lastIncome, lastSpend, rerolls, shopPurchases, shopRerolls, extraPlans;
    public List<Upgrade> shopStock=List.of(); public boolean recoveryBought, plansBought, rushExtraBought;
    private final Random shopRandom=new Random();
    private int nextId; private boolean pendingBreak; private double closingTime; private int rushLostAtStart;
    public Game(long seed,double dayLength,boolean practice){this(seed,dayLength,practice,12,0,0,false);}
    public Game(long seed,double dayLength,boolean practice,int floors,int extraSlots,int startingTips,boolean startingDispatch){this.floors=floors;this.tower=floors==12?"Startup Office":floors==25?"Corporate HQ":"Grand Hotel";this.extraSlots=extraSlots;this.startingTips=startingTips;this.tips=startingTips;this.smartUnlocked=startingDispatch;this.seed=seed;shopRandom.setSeed(seed ^ 0x7EA31L);this.random=new Random(seed);this.dayLength=dayLength;this.practice=practice;for(int i=0;i<floors;i++)queues.add(new ArrayList<>());cars.add(new Car(0));cars.add(new Car(1));if(floors>12)cars.add(new Car(2));engine=new EngineBridge(this);startDay();}
    public void emit(EventKind k,String t,int c,int f,int a){Event e=new Event(k,t,c,f,a);for(var l:listeners)l.accept(e);}
    public int count(Upgrade u){return upgrades.getOrDefault(u,0);}
    public int tags(String tag){return upgrades.entrySet().stream().filter(e->e.getKey().tag.equals(tag)).mapToInt(Map.Entry::getValue).sum()+(int)augments.stream().filter(a->a.tag.equals(tag)).count();}
    public int maxWeight(){return 650+150*count(Upgrade.CABLES)+75*count(Upgrade.COUNTERWEIGHT)+(tags("FREIGHT")>=2?100:0);}
    public int maxCells(){return 12+3*count(Upgrade.WIDER)+count(Upgrade.COUNTERWEIGHT);}
    public int space(Car c){return c.riders.stream().mapToInt(p->Math.max(1,p.type.cells-(tags("FREIGHT")>=4?1:0)-(augments.contains(Augment.BULK)?1:0))).sum();}
    public int space(Passenger p){return Math.max(1,p.type.cells-(tags("FREIGHT")>=4?1:0)-(augments.contains(Augment.BULK)?1:0));}
    public boolean isExpress(Car c){return c.express||tags("EXPRESS")>=4&&(c.weight()>=.8*maxWeight()||space(c)>=.8*maxCells());}
    public double speed(Car c){double s=1.65*Math.pow(1.25,count(Upgrade.SPEED))*Math.pow(1.12,count(Upgrade.TURBO));if(isExpress(c))s*=Math.pow(1.25,count(Upgrade.EXPRESS))*(tags("EXPRESS")>=2?1.1:1);if(augments.contains(Augment.COMPRESSION))s*=1+.2*c.weight()/maxWeight();if(augments.contains(Augment.MOMENTUM))s*=1+.05*c.momentum;if(augments.contains(Augment.HERO)&&phase.rush())s*=1+.1*(combo/10);if(tags("SPEED")>=6)s*=8;if(isExpress(c)&&tags("EXPRESS")>=6)s*=3;return s;}
    public double patienceDrain(){double v=Math.pow(.8,count(Upgrade.MUSIC))*Math.pow(.9,count(Upgrade.MIRROR));if(augments.contains(Augment.JAZZ))v*=Math.max(.35,.75-.01*(cleanTime/60));if(tags("HOSPITALITY")>=2)v/=1.1;return v;}
    public double patienceDrain(Passenger p){return patienceDrain()*(augments.contains(Augment.RED_CARPET)&&p.type!=Type.EXEC?1.2:1);}
    public int minute(){return Math.min(645,(int)(time/dayLength*645));}
    public String clock(){int m=420+minute();return String.format("%02d:%02d",m/60,m%60);}
    public String dayName(){return new String[]{"Monday","Tuesday","Wednesday","Thursday","Friday"}[day-1];}
    public int waiting(){return queues.stream().mapToInt(List::size).sum();}
    public int onboard(){return cars.stream().mapToInt(c->c.riders.size()).sum();}
    public boolean canBoard(Car c,Passenger p){return c.weight()+p.type.kg<=maxWeight()&&space(c)+space(p)<=maxCells();}
    public void sendDirection(int car,int floor,boolean up){if(ended||breakRoom||paused||!offers.isEmpty()||car<0||car>=cars.size()||floor<0||floor>=floors)return;engine.sendDirection(car,floor,up);}
    public void send(int car,int floor){if(ended||!offers.isEmpty()||breakRoom||car<0||car>=cars.size()||floor<0||floor>=floors)return;engine.send(car,floor);}
    public void assign(int passenger,int car){if(car<0||car>=cars.size()||ended||breakRoom||!offers.isEmpty())return;for(var q:queues)for(var p:q)if(p.id==passenger){p.assigned=car;engine.assign(p,car);return;}}
    public void express(int car){Car c=cars.get(car);c.express=!c.express;}
    public void hold(int car){Car c=cars.get(car);c.hold=!c.hold;}
    public void plan(){if(planCharges>0&&planRemaining<=0&&!ended&&!breakRoom&&offers.isEmpty()){planCharges--;planRemaining=10;}}
    public void toggleAuto(int car){if(smartUnlocked||practice)cars.get(car).auto=!cars.get(car).auto;}
    public void startDay(){time=0;spawnClock=.1;phase=Phase.EARLY;dayDelivered=dayLost=0;cleanTime=0;planCharges=3+count(Upgrade.FORECAST)+extraPlans;extraPlans=0;dailyIncome=0;dailySpend=0;rerolls=0;planRemaining=0;dayClosing=false;closingTime=0;bossTriggered=false;bossCar=-1;rushElapsed=0;stopStacks=0;pendingBreak=false;breakRoom=false;combo=0;for(Car c:cars){c.momentum=0;c.stops.clear();c.target=-1;c.position=0;c.doors=0;c.hold=false;c.outage=0;}engine.reset();modifier=switch(day){case 1->"Welcome to "+tower;case 2->"Casual Tuesday: +15% patience";case 3->"Coffee machine broken: floor 6 traffic";case 4->"Job fair: extra lobby traffic";default->floors==12?"CEO all-hands: top floor rush":floors==25?"Power inspection: one car offline in evening rush":"Checkout crisis: luggage surge at lunch";};}
    public void tick(double realDt){if(paused||ended||breakRoom||!offers.isEmpty())return;double dt=realDt*(planRemaining>0?.25:1);planRemaining=Math.max(0,planRemaining-realDt);time+=dt;cleanTime+=dt;if(phase.rush())rushElapsed+=dt;for(Car c:cars)c.outage=Math.max(0,c.outage-dt);Phase next=phase;for(Phase p:Phase.values())if(minute()>=p.start)next=p;
        if(next!=phase){boolean wasRush=phase.rush();phase=next;if(next.rush()){rushElapsed=0;rushLostAtStart=lost;emit(EventKind.RUSH_START,next.label.toUpperCase(Locale.ROOT),-1,-1,0);}if(wasRush){if(lost==rushLostAtStart){achievements.add("Zen Master");emit(EventKind.INFO,"Zen Master — clean rush!",-1,-1,0);}makeOffers();return;}}
        if(day==5&&floors==25&&phase==Phase.EVENING&&!bossTriggered){bossTriggered=true;bossCar=0;cars.getFirst().outage=practice?8:18;emit(EventKind.INFO,"Inspection: car A temporarily offline",0,-1,0);}
        if(!dayClosing&&time>=dayLength){dayClosing=true;closingTime=0;emit(EventKind.INFO,"Last call — clear the tower",-1,-1,0);}
        if(!dayClosing){spawnClock-=dt;while(spawnClock<=0){spawn();double rate=phase.rate*(1+.11*(day-1))*(day==4?1.18:1);if(practice)rate*=.8;if(phase.rush()&&augments.contains(Augment.OVERTIME))rate*=1.5;if(day==5&&floors==30&&phase==Phase.LUNCH)rate*=1.65;spawnClock+=(-Math.log(Math.max(.001,random.nextDouble()))+.18)/rate;}}
        else closingTime+=dt;
        for(var q:queues){for(Iterator<Passenger> it=q.iterator();it.hasNext();){Passenger p=it.next();p.age+=dt;p.patience-=dt*patienceDrain(p)*(phase.rush()&&tags("HOSPITALITY")>=6&&rushElapsed<30?0:1);if(p.patience<=0){it.remove();engine.remove(p);failure(p,false);}}}
        for(Car c:cars)for(Passenger p:c.riders)p.age+=dt;engine.step(dt);
        if(reputation<=0){finish(false);return;}
        if(dayClosing&&(waiting()+onboard()==0||closingTime>=35)){for(var q:queues){for(Passenger p:q)failure(p,false);q.clear();}for(Car c:cars){for(Passenger p:c.riders)failure(p,true);c.riders.clear();}engine.reset();if(reputation<=0){finish(false);return;}pendingBreak=true;makeOffers();}
    }
    private void spawn(){int o,d;switch(phase){case MORNING->{o=0;d=1+random.nextInt(floors-1);}case EVENING->{o=1+random.nextInt(floors-1);d=0;}case LUNCH->{o=random.nextBoolean()?2:random.nextInt(floors);d=o==2?random.nextInt(floors):2;}default->{o=random.nextInt(floors);d=random.nextInt(floors);}}if(floors==30&&day==5&&phase==Phase.LUNCH){o=1+random.nextInt(floors-1);d=0;}if(day==3&&random.nextDouble()<.35)d=5;if(day==5&&floors==12&&phase.rush()&&random.nextDouble()<.65){o=phase==Phase.EVENING?floors-1:random.nextInt(floors-1);d=phase==Phase.EVENING?0:floors-1;}if(o==d)d=(d+1)%floors;double r=random.nextDouble();Type t=floors==30&&r<.25?Type.GUEST:floors==25&&r<.12?Type.EXEC:r>=.52&&r<.57?Type.INTERVIEW:r>=.57&&r<.62?Type.INFLUENCER:r<.72?Type.WORKER:r<.85?Type.HEAVY:r<.94?Type.MOVER:Type.WHEELCHAIR;seen.add(t);queues.get(o).add(new Passenger(nextId++,o,d,t,day==2?1.15:1));}
    void failure(Passenger p,boolean complaint){lost++;dayLost++;combo=tags("CHAOS")>=6?Math.min(10000,combo*2+10):0;cleanTime=0;stopStacks=0;for(Car c:cars)c.momentum=0;int cost=p.type.penalty*(complaint?2:1);reputation=Math.max(0,reputation-cost);if(complaint)complaints++;emit(complaint?EventKind.COMPLAINT:EventKind.LEAVE,p.type.label+(complaint?" filed a complaint":" took the stairs"),-1,p.origin,cost);}
    void deliver(Car c,Passenger p){delivered++;dayDelivered++;if(delivered>=100)achievements.add("Century");if(p.type==Type.MOVER&&++bulkyDelivered>=10)achievements.add("Freight fan");boolean onTime=p.age<=p.initialPatience+25;if(onTime){combo++;bestCombo=Math.max(combo,bestCombo);if(combo>=25)achievements.add("On a roll");}else{combo=tags("CHAOS")>=6?Math.min(10000,combo*2+10):0;stopStacks=0;complaints++;reputation=Math.max(0,reputation-p.type.penalty);emit(EventKind.COMPLAINT,"Slow trip: "+p.type.label,c.id,p.destination,p.type.penalty);}double fare=4+4*count(Upgrade.TIP_JAR)+Math.abs(p.origin-p.destination)*1.5+Math.max(0,12-p.age*.2);double mult=1;if(augments.contains(Augment.FREIGHT)&&p.type==Type.MOVER)mult*=3;if(tags("HOSPITALITY")>=4)mult*=1.25;if(p.type==Type.EXEC&&p.age<20)mult*=2;if(augments.contains(Augment.RED_CARPET)&&p.type==Type.EXEC)mult*=5;if(augments.contains(Augment.CHAOS))mult*=1+.01*stopStacks;if(augments.contains(Augment.OVERTIME))mult*=2;if(augments.contains(Augment.CONCIERGE)&&p.age<25)mult*=1.5;if(p.type==Type.INTERVIEW&&p.age<30)mult*=2;if(p.type==Type.INFLUENCER&&onTime)reputation=Math.min(100,reputation+1);mult*=Math.pow(1.1,count(Upgrade.CHAOS_CHIP));if(tags("CHAOS")>=4)mult*=1.2;long points=Math.min(100000000L,Math.round(fare*mult*(1+.1*combo)));score+=points;
        double cashFare=2+1.5*count(Upgrade.TIP_JAR)+Math.abs(p.origin-p.destination)*.35+Math.max(0,3-p.age*.05);
        int tip=(int)Math.min(100000000,Math.round(cashFare*mult*(1+.12*Math.sqrt(combo))));tip=Math.min(tip,Integer.MAX_VALUE-tips);tips+=tip;grossTips+=tip;dailyIncome=(int)Math.min(Integer.MAX_VALUE,(long)dailyIncome+tip);emit(EventKind.DELIVERY,"+"+tip+" tips",c.id,p.destination,tip);}
    private ArrayList<Upgrade> pool(){var pool=new ArrayList<>(Arrays.asList(Upgrade.values()));if(cars.size()>=5)pool.remove(Upgrade.CAR);if(smartUnlocked)pool.remove(Upgrade.SMART);if(costUnlocked)pool.remove(Upgrade.COST);if(parkingUnlocked)pool.remove(Upgrade.PARK);if(reassignUnlocked)pool.remove(Upgrade.REASSIGN);if(priorityUnlocked)pool.remove(Upgrade.PRIORITY);if(zoneUnlocked)pool.remove(Upgrade.ZONE);if(reputation>=95)pool.remove(Upgrade.BUFFER);return pool;}
    private void makeOffers(){var pool=pool();Collections.shuffle(pool,random);offers=List.copyOf(pool.subList(0,3));rerolls=0;rushExtraBought=false;}
    private int scaledPrice(double base){return Math.max(10,(int)(5*Math.ceil(base*1.5*Math.pow(dayLength/300.0,.85)*(1+.12*(day-1))/5)));}
    public int rerollPrice(){return scaledPrice(45*Math.pow(1.7,Math.min(rerolls,12)));}
    private boolean spend(int amount){if(amount<0||tips<amount)return false;tips-=amount;spentTips+=amount;dailySpend=(int)Math.min(Integer.MAX_VALUE,(long)dailySpend+amount);return true;}
    public boolean reroll(){if(offers.isEmpty()||!spend(rerollPrice()))return false;int n=rerolls;boolean extra=rushExtraBought;makeOffers();rerolls=n+1;rushExtraBought=extra;return true;}
    private void install(Upgrade u){upgrades.merge(u,1,Integer::sum);if(u==Upgrade.CAR){cars.add(new Car(cars.size()));engine.addCar();}if(u==Upgrade.SMART)smartUnlocked=true;if(u==Upgrade.COST){smartUnlocked=true;costUnlocked=true;}if(u==Upgrade.PARK){smartUnlocked=true;parkingUnlocked=true;}if(u==Upgrade.REASSIGN){smartUnlocked=true;costUnlocked=true;reassignUnlocked=true;}if(u==Upgrade.PRIORITY){smartUnlocked=true;priorityUnlocked=true;}if(u==Upgrade.ZONE){smartUnlocked=true;zoneUnlocked=true;}if(u==Upgrade.BUFFER)reputation=Math.min(100,reputation+8);emit(EventKind.INFO,"Installed: "+u.name,-1,-1,0);}
    public void pick(int index){if(index<0||index>=offers.size())return;install(offers.get(index));offers=List.of();if(pendingBreak){pendingBreak=false;lastIncome=dailyIncome;lastSpend=dailySpend;if(day==5)finish(true);else{breakRoom=true;openShop();}}}
    private void openShop(){shopPurchases=0;shopRerolls=0;recoveryBought=false;plansBought=false;refreshStock();}
    private void refreshStock(){var list=pool();list.remove(Upgrade.BUFFER);Collections.shuffle(list,shopRandom);shopStock=List.copyOf(list.subList(0,Math.min(4,list.size())));}
    private double upgradeBase(Upgrade u){return switch(u){case CAR->440;case COST,REASSIGN,PARK,SMART,ZONE,PRIORITY->290;case SPEED,WIDER,CABLES->240;default->175;};}
    public int shopPrice(Upgrade u){return scaledPrice(upgradeBase(u)*Math.pow(1.35,Math.min(8,count(u)))*Math.pow(1.22,Math.min(12,shopPurchases)));}
    public boolean extraAvailable(){return !rushExtraBought&&!(day==5&&pendingBreak);}
    public int extraPrice(Upgrade u){return scaledPrice(upgradeBase(u)*1.45*Math.pow(1.35,Math.min(8,count(u))));}
    public boolean buyExtra(int index){if(ended||breakRoom||rushExtraBought||day==5&&pendingBreak||index<0||index>=offers.size()||offers.size()<2)return false;Upgrade u=offers.get(index);if(!spend(extraPrice(u)))return false;rushExtraBought=true;install(u);var list=new ArrayList<>(offers);list.remove(index);var valid=pool();list.removeIf(v->!valid.contains(v));if(list.size()<2){valid.removeAll(list);Collections.shuffle(valid,shopRandom);while(list.size()<2&&!valid.isEmpty())list.add(valid.removeFirst());}offers=List.copyOf(list);return true;}
    public boolean buyUpgrade(Upgrade u){if(!breakRoom||!shopStock.contains(u)||!pool().contains(u)||!spend(shopPrice(u)))return false;install(u);shopPurchases++;var list=new ArrayList<>(shopStock);list.remove(u);var valid=pool();list.removeIf(v->!valid.contains(v));shopStock=List.copyOf(list);return true;}
    public int shopRefreshPrice(){return scaledPrice(65*Math.pow(1.8,Math.min(shopRerolls,12)));}
    public boolean refreshShop(){if(!breakRoom||!spend(shopRefreshPrice()))return false;shopRerolls++;refreshStock();return true;}
    public int recoveryPrice(){return scaledPrice(150);}
    public int plansPrice(){return scaledPrice(110);}
    public boolean buyRecovery(){if(!breakRoom||recoveryBought||reputation==100||!spend(recoveryPrice()))return false;recoveryBought=true;reputation=Math.min(100,reputation+12);return true;}
    public boolean buyPlans(){if(!breakRoom||plansBought||!spend(plansPrice()))return false;plansBought=true;extraPlans+=2;return true;}
    public void toggleAugment(Augment a){if(!breakRoom||!availableAugments.contains(a))return;if(!augments.remove(a)&&augments.size()<2+extraSlots)augments.add(a);}
    public void nextDay(){if(breakRoom){day++;startDay();}}
    public void finish(boolean win){if(ended)return;ended=true;won=win;if(win)achievements.add("Contract complete");if(win&&complaints==0&&lost==0)achievements.add("Perfect week");if(bulkyDelivered>=10)achievements.add("Freight fan");if(bestCombo>=50)achievements.add("Unstoppable");if(reassignments>=5)achievements.add("Traffic controller");if(!win&&day==1)achievements.add("Monday blues");blueprints=Math.max(1,delivered/10+day*2+(win?15:0)+achievements.size()*2);
        // A modest, diminishing end-of-contract conversion. Failed runs still keep their earned blueprints,
        // but only completed contracts can sell their unused budget to corporate.
        if(win){while(cashoutBlueprints<50){int cost=(int)(5*Math.ceil((150+100.0*cashoutBlueprints)*Math.pow(dayLength/300.0,.85)/5));if(!spend(cost))break;cashoutBlueprints++;cashoutTips+=cost;}blueprints+=cashoutBlueprints;}emit(EventKind.INFO,win?"Week complete!":"Contract terminated",-1,-1,0);}
}
