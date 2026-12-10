package overcapacity;

import com.elevatorsim.core.*;
import com.elevatorsim.dispatch.*;
import java.util.*;

/** Adapts the original elevator simulator to real-time game controls. No movement is simulated here. */
public final class EngineBridge {
    private final Game game;
    private Building building;
    private Dispatcher nearest, parking;
    private final Map<Game.Passenger,Passenger> nativePassengers=new IdentityHashMap<>();
    private final Map<Passenger,Game.Passenger> gamePassengers=new IdentityHashMap<>();
    private double now,lastReassign; private final Map<HallCall,Integer> manualCalls=new HashMap<>();
    EngineBridge(Game game){this.game=game;}
    public Building building(){return building;}
    private BuildingConfig physics(Game.Car car){return new BuildingConfig(game.floors,game.cars.size(),64,1/game.speed(car),.65*Math.pow(.85,game.count(Game.Upgrade.DOORS))*(game.tags("SPEED")>=2?.8:1),.08,.12);}
    void reset(){
        nativePassengers.clear();gamePassengers.clear();now=0;lastReassign=0;manualCalls.clear();
        building=new Building(physics(game.cars.getFirst()));nearest=new NearestCarDispatcher();parking=new CostBasedDispatcher(false,true);
        building.rules(new Building.Rules(){
            public boolean canBoard(Elevator e,Passenger p){Game.Passenger gp=gamePassengers.get(p);return gp!=null&&(gp.assigned<0||gp.assigned==e.id())&&fits(e,gp);}
            public double extraDwell(Elevator e,Passenger p){var gp=gamePassengers.get(p);return gp.type==Game.Type.MOVER&&!game.augments.contains(Game.Augment.FREIGHT)?.6:gp.type==Game.Type.WHEELCHAIR?.45:0;}
            public boolean eligible(Elevator e,HallCall call){return eligibleCar(e,call);}
        });
        for(Elevator e:building.elevators())sync(e);
    }
    private boolean fits(Elevator e,Game.Passenger p){int kg=0,cells=0;for(Passenger rider:e.riders()){Game.Passenger gp=gamePassengers.get(rider);kg+=gp.type.kg;cells+=game.space(gp);}return kg+p.type.kg<=game.maxWeight()&&cells+game.space(p)<=game.maxCells();}
    private boolean eligibleCar(Elevator e,HallCall c){Game.Car car=game.cars.get(e.id());if(car.outage>0||!car.auto||car.hold||game.isExpress(car)&&!e.riders().isEmpty())return false;for(Passenger p:building.waitingPassengers(c)){Game.Passenger gp=gamePassengers.get(p);if((gp.assigned<0||gp.assigned==e.id())&&fits(e,gp))return true;}return false;}
    void addCar(){building.addCar();}
    private Passenger ensure(Game.Passenger gp){return nativePassengers.computeIfAbsent(gp,p->{Passenger n=new Passenger(p.id,p.origin,p.destination,Math.max(0,now-p.age));gamePassengers.put(n,p);building.addPassenger(n);HallCall c=new HallCall(p.origin,n.direction());nearest.onHallButtonPressed(c,now);parking.onHallButtonPressed(c,now);return n;});}
    void remove(Game.Passenger gp){Passenger p=nativePassengers.remove(gp);if(p!=null){building.removePassenger(p);gamePassengers.remove(p);}}
    void send(int car,int floor){for(Game.Passenger gp:game.queues.get(floor))ensure(gp);Elevator e=building.elevators().get(car);boolean assigned=false;for(Direction d:List.of(Direction.UP,Direction.DOWN)){HallCall call=new HallCall(floor,d);if(building.activeCalls().containsKey(call)){building.assign(call,e);manualCalls.put(call,car);assigned=true;}}if(!assigned)e.requestFloor(floor);sync(e);}
    void sendDirection(int car,int floor,boolean up){for(Game.Passenger gp:game.queues.get(floor))ensure(gp);HallCall call=new HallCall(floor,up?Direction.UP:Direction.DOWN);if(building.activeCalls().containsKey(call)){building.assign(call,building.elevators().get(car));manualCalls.put(call,car);sync(building.elevators().get(car));}}
    public double eta(int car,int floor,boolean up){Game.Car c=game.cars.get(car);if(c.outage>0||c.hold)return Double.POSITIVE_INFINITY;return RouteEstimator.estimate(building.elevators().get(car),new HallCall(floor,up?Direction.UP:Direction.DOWN),physics(c)).etaSec();}
    void assign(Game.Passenger gp,int car){Passenger p=ensure(gp);HallCall call=new HallCall(p.origin(),p.direction());building.assign(call,building.elevators().get(car));manualCalls.put(call,car);sync(building.elevators().get(car));}
    void step(double dt){
        for(var q:game.queues)for(var p:q)ensure(p);
        // Clear stale reservations and allow manual cars to collect only their assigned calls.
        manualCalls.keySet().removeIf(c->!building.activeCalls().containsKey(c));
        for(var entry:new ArrayList<>(building.activeCalls().entrySet())){Elevator e=entry.getValue();if(e==null)continue;boolean any=false;for(Passenger p:building.waitingPassengers(entry.getKey())){var gp=gamePassengers.get(p);if(gp.assigned<0||gp.assigned==e.id()){any=true;break;}}if(!any||game.cars.get(e.id()).outage>0&&!manualCalls.containsKey(entry.getKey()))building.unassign(entry.getKey());}
        var calls=building.unassignedCalls();if(game.priorityUnlocked)calls.sort(Comparator.comparingDouble(this::urgency));
        if(game.reassignUnlocked&&now-lastReassign>=5){lastReassign=now;for(var entry:new ArrayList<>(building.activeCalls().entrySet())){HallCall c=entry.getKey();Elevator old=entry.getValue();if(old==null||manualCalls.containsKey(c)||!game.cars.get(old.id()).auto||hasReservation(c))continue;double bestCost=eligibleCar(old,c)?dispatchCost(old,c):Double.POSITIVE_INFINITY;Elevator best=old;for(Elevator candidate:building.elevators())if(candidate!=old&&eligibleCar(candidate,c)){double cost=dispatchCost(candidate,c);if(cost+5<bestCost){bestCost=cost;best=candidate;}}if(best!=old){building.assign(c,best);game.reassignments++;}}}
        for(HallCall c:calls){
            Elevator best=null;
            // Explicit passenger reservations take precedence over automatic dispatch.
            for(Passenger p:building.waitingPassengers(c)){var gp=gamePassengers.get(p);if(gp.assigned>=0){Elevator e=building.elevators().get(gp.assigned);if(game.cars.get(e.id()).outage<=0&&fits(e,gp)){best=e;break;}}}
            if(best==null&&manualCalls.containsKey(c)){Elevator reserved=building.elevators().get(manualCalls.get(c));if(game.cars.get(reserved.id()).outage<=0)for(Passenger p:building.waitingPassengers(c)){Game.Passenger gp=gamePassengers.get(p);if((gp.assigned<0||gp.assigned==reserved.id())&&fits(reserved,gp)){best=reserved;break;}}if(best==null)continue;}
            if(best==null&&(game.costUnlocked||game.zoneUnlocked)){double min=Double.POSITIVE_INFINITY;for(Elevator e:building.elevators())if(eligibleCar(e,c)){double cost=dispatchCost(e,c);if(cost<min){min=cost;best=e;}}}
            else if(best==null)best=nearest.assign(c,building,now);
            if(best!=null)building.assign(c,best);
        }
        if(game.parkingUnlocked)parking.onTick(building,now);
        for(Elevator e:building.elevators()){
            Game.Car car=game.cars.get(e.id());e.setExpress(game.isExpress(car));e.setHeld(car.hold);if(!car.auto||!game.parkingUnlocked)e.setParkingFloor(null);
            List<Passenger> before=List.copyOf(e.riders());int stops=e.stopCount();
            if(car.outage>0){sync(e);continue;}building.step(e,dt,now,physics(car));
            if(e.stopCount()>stops){car.momentum=game.isExpress(car)?car.momentum+1:0;game.stopStacks++;game.emit(Game.EventKind.STOP,"Car stopped",e.id(),e.floor(),0);}
            for(Passenger p:before)if(p.isDelivered()){Game.Passenger gp=gamePassengers.remove(p);nativePassengers.remove(gp);game.deliver(car,gp);}
            for(Passenger p:e.riders())if(!before.contains(p)){Game.Passenger gp=gamePassengers.get(p);game.queues.get(gp.origin).remove(gp);game.sumWait+=p.waitTime();game.boardedCount++;game.maxWaitSeconds=Math.max(game.maxWaitSeconds,(int)p.waitTime());game.emit(Game.EventKind.BOARD,gp.type.label+" boarded",e.id(),e.floor(),0);}
            sync(e);
        }
        now+=dt;
    }
    private boolean hasReservation(HallCall c){return building.waitingPassengers(c).stream().anyMatch(p->gamePassengers.get(p).assigned>=0);}
    private double urgency(HallCall c){return building.waitingPassengers(c).stream().mapToDouble(p->gamePassengers.get(p).patience).min().orElse(999);}
    private double dispatchCost(Elevator e,HallCall c){Game.Car gc=game.cars.get(e.id());double cost=CostBasedDispatcher.cost(e,c,physics(gc));double ratio=Math.max(gc.weight()/(double)game.maxWeight(),game.space(gc)/(double)game.maxCells());if(ratio>=.8)cost+=120*ratio;if(game.zoneUnlocked){int zone=Math.min(game.cars.size()-1,c.floor()*game.cars.size()/game.floors);if(zone!=e.id())cost+=8;}return cost;}
    private void sync(Elevator e){Game.Car car=game.cars.get(e.id());car.position=e.position();car.doors=e.state()==Elevator.State.DOORS_OPEN?Math.max(.001,e.dwellRemaining()):0;car.stops.clear();var stops=e.stopsSnapshot();car.stops.addAll(stops.carCalls());for(HallCall c:stops.hallCalls())car.stops.add(c.floor());car.target=car.stops.stream().min(Comparator.comparingDouble(f->Math.abs(f-car.position))).orElse(-1);car.riders.clear();for(Passenger p:e.riders())car.riders.add(gamePassengers.get(p));}
}
