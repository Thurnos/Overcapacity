package overcapacity;

import java.awt.image.BufferedImage;
import java.nio.file.Files;
import java.util.*;

public class EconomyTest {
    static void check(boolean b,String m){if(!b)throw new AssertionError(m);}
    static Game shift(int floors,double length,long seed){Game g=new Game(seed,length,true,floors,0,0,false);g.cars.forEach(c->c.auto=true);return g;}
    static void advanceToNight(Game g){for(int i=0;i<50000&&!g.breakRoom&&!g.ended;i++){g.tick(.05);if(!g.offers.isEmpty())g.pick(0);g.cars.forEach(c->c.auto=true);}check(g.breakRoom,"night reached");}
    static void ledger(Game g){check(g.tips==g.startingTips+g.grossTips-g.spentTips,"wallet reconciles to receipts and spend");check(g.tips>=0,"wallet not negative");}
    public static void main(String[] args)throws Exception{
        Game g=shift(12,90,42);g.spawnClock=10000;
        g.offers=List.of(Game.Upgrade.SPEED,Game.Upgrade.DOORS,Game.Upgrade.CABLES);
        check(!g.buyExtra(0)&&!g.reroll(),"cannot purchase with empty wallet");
        g.offers=List.of();advanceToNightAfterReset(g);
        check(g.shopStock.size()==4,"four shop offers");
        int balance=g.tips;var u=g.shopStock.getFirst();int cost=g.shopPrice(u);int n=g.count(u);
        if(balance<cost){g.tips+=cost;g.startingTips+=cost;}
        balance=g.tips;check(g.buyUpgrade(u),"shop purchase");check(g.tips==balance-cost&&g.count(u)==n+1&&!g.shopStock.contains(u),"purchase applies and charges exactly once");check(!g.buyUpgrade(u),"sold-out item cannot be bought twice");check(g.shopPrice(u)>cost,"repeat upgrades cost more");
        g.tips+=10000;g.startingTips+=10000;int refresh=g.shopRefreshPrice();check(g.refreshShop()&&g.shopRefreshPrice()>refresh,"refresh escalates");g.reputation=70;int recovery=g.recoveryPrice();balance=g.tips;check(g.buyRecovery()&&g.reputation==82&&g.tips==balance-recovery&&!g.buyRecovery(),"recovery once per night");check(g.buyPlans()&&!g.buyPlans(),"planning once per night");ledger(g);g.nextDay();check(g.planCharges==5+g.count(Game.Upgrade.FORECAST),"purchased charges apply next day");check(!g.buyPlans()&&!g.refreshShop(),"shop closed during live play");
        g.offers=List.of(Game.Upgrade.SPEED,Game.Upgrade.DOORS,Game.Upgrade.CABLES);balance=g.tips;int extra=g.extraPrice(Game.Upgrade.SPEED);check(g.buyExtra(0)&&g.tips==balance-extra&&g.offers.size()==2,"paid extra leaves free selection");check(!g.buyExtra(0),"one extra per rush");int r=g.rerollPrice();check(g.reroll()&&g.rerollPrice()>r&&!g.buyExtra(0),"reroll cannot bypass extra limit");g.pick(0);ledger(g);
        Game p=shift(12,90,7);p.combo=1000;p.deliver(p.cars.getFirst(),new Game.Passenger(1,0,10,Game.Type.WORKER,1));check(p.score>p.tips*10L,"score grows independently of spendable currency");ledger(p);p.tips+=2000;p.startingTips+=2000;p.finish(true);check(p.cashoutBlueprints>0&&p.cashoutTips>0&&p.tips<2000,"completed contract redeems surplus");ledger(p);
        System.setProperty("overcapacity.profile",Files.createTempDirectory("oc4-test").resolve("profile.properties").toString());Desktop d=new Desktop(false);d.setSize(Desktop.W,Desktop.H);d.start(true,true);advanceToNight(d.game);d.shop=true;var img=new BufferedImage(Desktop.W,Desktop.H,BufferedImage.TYPE_INT_RGB);var graphics=img.createGraphics();d.paint(graphics);graphics.dispose();check(d.hits.size()>=8,"shop controls render");
        System.out.println("PASS: wallet reconciliation, insufficient funds, shop purchase, sold-out stock, price escalation, paid extras, reroll protection, once-per-night services, score separation, shop rendering.");
        System.out.println("tower,mode,seed,delivered,gross,spent,left,score,paid upgrades,cashout tips,cashout BP,won");
        for(int floors:new int[]{12,25,30})for(double length:new double[]{90,300})for(long seed:new long[]{42,2026}){
            Game run=shift(floors,length,seed);int paid=0;
            for(int i=0;i<100000&&!run.ended;i++){
                run.tick(.05);if(!run.offers.isEmpty()){
                    if(run.extraAvailable()&&run.day>1){int ix=run.offers.indexOf(Game.Upgrade.CAR);if(ix<0)ix=run.offers.indexOf(Game.Upgrade.SPEED);if(ix>=0&&run.tips>=run.extraPrice(run.offers.get(ix))*1.4&&run.buyExtra(ix))paid++;}
                    int ix=run.offers.indexOf(Game.Upgrade.CAR);run.pick(ix<0?0:ix);run.cars.forEach(c->c.auto=true);
                }
                if(run.breakRoom){if(run.reputation<90)run.buyRecovery();for(Game.Upgrade stock:List.copyOf(run.shopStock)){if(run.tips>=run.shopPrice(stock)*1.15&&run.buyUpgrade(stock))paid++;}if(run.tips>=run.plansPrice()*2)run.buyPlans();run.cars.forEach(c->c.auto=true);run.nextDay();}
                ledger(run);
            }
            check(run.ended,"week terminates");System.out.printf(Locale.US,"%s,%s,%d,%d,%d,%d,%d,%d,%d,%d,%d,%s%n",run.tower,length==90?"quick":"normal",seed,run.delivered,run.grossTips,run.spentTips,run.tips,run.score,paid,run.cashoutTips,run.cashoutBlueprints,run.won);
        }
    }
    private static void advanceToNightAfterReset(Game g){g.spawnClock=.1;advanceToNight(g);}
}
