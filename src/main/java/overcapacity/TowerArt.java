package overcapacity;

import java.awt.*;
import java.awt.geom.*;


/** Procedural cutaway illustration; all motion is presentation-only. */
final class TowerArt {
    private static Color c(int rgb){return new Color(rgb);}
    private static void rect(Graphics2D g,double x,double y,double w,double h,Color c){g.setColor(c);g.fill(new Rectangle2D.Double(x,y,w,h));}
    private static void oval(Graphics2D g,double x,double y,double w,double h,Color c){g.setColor(c);g.fill(new Ellipse2D.Double(x,y,w,h));}
    private static void gradient(Graphics2D g,double x,double y,double w,double h,Color a,Color b,boolean vertical){if(w<=0||h<=0)return;g.setPaint(new GradientPaint((float)x,(float)y,a,(float)(x+(vertical?0:w)),(float)(y+(vertical?h:0)),b));g.fill(new Rectangle2D.Double(x,y,w,h));}
    static void room(Graphics2D source,int floor,int x,int y,int w,int h,boolean hotel,boolean rush,double day){
        Graphics2D g=(Graphics2D)source.create();g.clipRect(x,y,w,h);g.translate(x,y);g.scale(w/480.0,h/47.0);boolean lobby=floor==0, cafe=floor==2, meeting=floor%4==0;
        Color wall=hotel?c(0x9a806b):c(0x627a80), trim=hotel?c(0x49332b):c(0x354a50);
        gradient(g,0,0,480,47,wall.darker(),wall,true);
        for(int i=0;i<5;i++){int xx=7+i*95; boolean corner=(floor*3+i*5)%7==0;
            rect(g,xx,3,83,27,trim);gradient(g,xx+2,5,79,23,day>.82?c(0x30374f):c(0x91b3c3),day>.82?c(0x9b6b68):c(0x496b7d),true);
            // distant skyline, window mullions and soft reflected light
            for(int j=0;j<6;j++){int bh=4+Math.floorMod(floor*13+i*7+j*11,15);int bx=xx+3+j*13;rect(g,bx,28-bh,11,bh,c(0x405963));if(day>.72)rect(g,bx+3,30-bh,2,2,c(0xe1b975));}
            rect(g,xx+40,5,2,23,trim);rect(g,xx+2,15,79,1,trim);rect(g,xx+3,5,77,1,new Color(230,239,231,100));
            rect(g,xx,29,83,2,hotel?c(0xc9a887):c(0x8e9b97));
            if(lobby){if(i==1||i==3){gradient(g,xx+7,27,62,11,c(0xcfaa76),c(0x77523e),true);rect(g,xx+7,26,62,2,c(0xefd4a3));rect(g,xx+32,21,14,5,c(0x243b42));}else plant(g,xx+28,28);}
            else if(hotel&&!cafe){rect(g,xx+12,26,49,10,c(0x6a4838));gradient(g,xx+13,25,48,8,c(0xd0bda6),c(0x8d7565),true);rect(g,xx+15,24,12,4,c(0xe9d8bd));rect(g,xx+65,26,3,10,trim);oval(g,xx+61,20,11,7,c(0xe9ba71));}
            else if(corner&&!cafe&&!meeting){rect(g,xx+7,15,28,25,hotel?c(0x76513f):c(0x3e555c));for(int j=0;j<3;j++){rect(g,xx+9,17+j*7,24,1,c(0xc5b69a));for(int k=0;k<4;k++)rect(g,xx+11+k*5,12+j*7+1,3,5,c(0x8b9b8c+k*0x080302));}plant(g,xx+53,27);}
            else if(cafe||meeting){oval(g,xx+13,25,58,8,hotel?c(0xd2ab76):c(0xb3946c));rect(g,xx+39,31,3,7,trim);for(int j=0;j<3;j++){rect(g,xx+15+j*21,34,10,4,c(0x364950));rect(g,xx+17+j*21,38,2,3,trim);}}
            else{rect(g,xx+7,29,67,3,c(0xc2aa87));rect(g,xx+11,32,2,8,trim);rect(g,xx+69,32,2,8,trim);rect(g,xx+24,20,17,9,c(0x26373e));rect(g,xx+25,21,15,6,c(0x79a9b5));rect(g,xx+31,28,3,2,trim);rect(g,xx+53,33,12,5,c(0x41545a));rect(g,xx+57,38,2,3,trim);}
            if(i%2==0){rect(g,xx+15,2,42,1,c(0xede0bd));gradient(g,xx+15,3,42,6,new Color(255,235,174,55),new Color(255,235,174,0),true);}
        }
        gradient(g,0,39,480,7,hotel?c(0x8f6c50):c(0x6c8285),c(0x34494e),true);
        for(int i=0;i<16;i++)rect(g,i*31,40,1,5,new Color(12,26,34,55));
        rect(g,0,45,480,2,c(0x131f25));for(int i=0;i<5;i++){int xx=i*95;gradient(g,xx,0,5,45,c(0x3e5257),c(0x87908a),false);rect(g,xx+4,0,1,45,new Color(0,0,0,60));}if(lobby){rect(g,0,39,480,6,c(0x8b8b7e));for(int j=0;j<16;j++)rect(g,j*31,40,1,5,c(0x555d5b));}rect(g,0,0,480,2,c(0x18272e));
        if(rush)rect(g,0,0,480,1,c(0xbf9460));g.dispose();
    }
    private static void plant(Graphics2D g,int x,int y){rect(g,x+3,y+6,10,8,c(0x9c7658));oval(g,x-2,y-2,13,9,c(0x355d49));oval(g,x+8,y-5,10,13,c(0x53785c));oval(g,x+2,y-9,9,13,c(0x709076));}
    static void shaft(Graphics2D g,int x,int y,int h,boolean active,boolean stop,boolean selected){
        gradient(g,x,y,65,h-1,c(0x101a22),active?c(0x293d45):c(0x202c32),false);
        rect(g,x+3,y,2,h-1,c(0x53626a));rect(g,x+60,y,2,h-1,c(0x0a141c));
        if(active){rect(g,x+18,y,1,h-1,c(0x5b6769));rect(g,x+45,y,1,h-1,c(0x5b6769));rect(g,x+31,y,2,h-1,c(0x10181d));if(stop)oval(g,x+28,y+h/2.-3,7,7,selected?Desktop.TEAL:Desktop.BLUE);}
        rect(g,x,y+h-2,65,1,c(0x36464d));
    }
    static void car(Graphics2D g,int x,int y,int h,double open,Game.Car car,boolean selected){
        Color accent=car.outage>0?Desktop.RED:selected?Desktop.TEAL:Desktop.BLUE;
        rect(g,x+6,y+4,58,h-3,new Color(0,0,0,120));gradient(g,x+3,y+1,59,h-3,c(0xb7c2bd),c(0x536267),true);
        rect(g,x+7,y+4,51,h-9,c(0x182127));gradient(g,x+9,y+5,47,h-11,c(0x83684f),c(0x302a2b),true);
        rect(g,x+10,y+5,45,2,c(0xffdda0));
        if(open>.22&&h>28){int n=Math.min(4,car.riders.size());for(int i=0;i<n;i++){Graphics2D p=(Graphics2D)g.create();p.translate(x+10+i*10,y+9);p.scale(.48,.75);person(p,car.riders.get(i),0,0,0);p.dispose();}}
        int panel=(int)Math.round(24*(1-open));if(panel>0){gradient(g,x+8,y+5,panel,h-11,c(0xb6c1bd),c(0x54656b),false);gradient(g,x+57-panel,y+5,panel,h-11,c(0x687a80),c(0xb6c1bd),false);rect(g,x+8+panel-1,y+5,1,h-11,c(0x273940));rect(g,x+57-panel,y+5,1,h-11,c(0x273940));}
        rect(g,x+3,y+1,59,2,accent);rect(g,x+3,y+h-3,59,1,c(0xa6b1ab));if(selected){rect(g,x+3,y+1,2,h-3,accent);rect(g,x+60,y+1,2,h-3,accent);}if(car.express)rect(g,x+14,y+3,38,1,Desktop.GOLD);
    }
    static void cabin(Graphics2D source,int x,int y,int w,int h,Game.Car car,double door){Graphics2D g=(Graphics2D)source.create();g.clipRect(x,y,w,h);g.translate(x,y);g.scale(w/150.0,h/73.0);gradient(g,0,0,150,73,c(0x101b23),c(0x26373e),true);rect(g,15,3,120,67,c(0x9ea9a6));gradient(g,19,7,112,59,c(0x65594f),c(0x332d2d),true);for(int i=0;i<6;i++)rect(g,20+i*19,8,1,45,c(0x9a836b));rect(g,23,11,104,4,c(0xffe6b6));g.setColor(c(0x857867));g.fillPolygon(new int[]{20,130,144,6},new int[]{51,51,67,67},4);for(int i=0;i<4;i++){rect(g,23,24+i*4,4,2,c(0xc7d4ce));}int n=Math.min(car.riders.size(),6);for(int i=0;i<n;i++){Graphics2D a=(Graphics2D)g.create();a.translate(28+(i%3)*31,22+(i/3)*8);a.scale(1.05,1.05);person(a,car.riders.get(i),0,0,0);a.dispose();}rect(g,15,66,120,4,c(0xb8c3c0));int left=(int)(8*(1-door));rect(g,15,7,left,59,c(0x687a80));rect(g,135-left,7,left,59,c(0x687a80));g.dispose();}
    static void person(Graphics2D g,Game.Passenger p,int x,int y,double motion){
        Graphics2D a=(Graphics2D)g.create();a.translate(x,y+motion);Color cloth=switch(p.type){case WORKER->c(0x618b83);case HEAVY->c(0x799ab4);case MOVER->c(0xa9874d);case WHEELCHAIR->c(0x8f78aa);case EXEC->c(0x8b5555);case INTERVIEW->c(0xb47c55);case INFLUENCER->c(0xb47b9a);case GUEST->c(0x568baf);};Color skin=switch(Math.floorMod(p.id,4)){case 0->c(0xe4b48d);case 1->c(0xad795c);case 2->c(0x795044);default->c(0xe4c6a9);};
        oval(a,3,22,22,4,new Color(0,0,0,80));
        if(p.type==Game.Type.WHEELCHAIR){oval(a,3,11,15,15,c(0x24333b));oval(a,5,13,11,11,c(0x93a4a8));oval(a,7,15,7,7,c(0x36454e));rect(a,12,15,10,4,cloth);rect(a,19,18,3,5,c(0x25363d));}else{int shift=(int)Math.round(motion);rect(a,9,17,4,6+shift,c(0x28363d));rect(a,15,17,4,6-shift,c(0x34444b));rect(a,8,22+shift,6,2,c(0x17232b));rect(a,14,22-shift,6,2,c(0x17232b));}
        int width=p.type==Game.Type.HEAVY?15:11;gradient(a,14-width/2.,8,width,12,cloth.brighter(),cloth.darker(),false);rect(a,8,9,3,9,cloth.darker());rect(a,18,9,3,9,cloth.darker());oval(a,10,0,9,9,skin);oval(a,10,0,9,4,c(0x392d29));rect(a,17,5,1,1,c(0x262525));
        if(p.type==Game.Type.MOVER){gradient(a,0,11,26,10,c(0xb59869),c(0x73563c),true);rect(a,1,8,5,10,c(0x9d7c53));rect(a,21,8,5,10,c(0x9d7c53));rect(a,3,20,3,3,c(0x49352c));rect(a,20,20,3,3,c(0x49352c));}
        if(p.type==Game.Type.GUEST||p.type==Game.Type.EXEC||p.type==Game.Type.INTERVIEW){rect(a,22,12,5,2,c(0x25323a));gradient(a,20,14,8,9,c(0xc2a27d),c(0x745a45),false);rect(a,21,23,2,2,c(0x263038));}
        if(p.type==Game.Type.INFLUENCER){rect(a,22,5,4,7,c(0x252f35));rect(a,23,6,2,4,c(0xb2d4d7));}a.dispose();
    }
}
