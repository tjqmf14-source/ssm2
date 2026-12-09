package com.ssm.app;

/** Hand-rasterized native-resolution sprites. Transparent ARGB pixels; no platform dependencies. */
public final class MonsterArt {
    private MonsterArt() {}
    private static final int INK=0xff171727, BONE=0xffffe5af, WHITE=0xfffff7d5;
    private static int c(int rgb){return 0xff000000|rgb;}
    private static final class P {
        final int w,h; final int[][] a; int frame;
        P(int w,int h){this.w=w;this.h=h;a=new int[h][w];}
        void dot(int x,int y,int color){if(x>=0&&y>=0&&x<w&&y<h)a[y][x]=color;}
        void box(int x,int y,int ww,int hh,int color){for(int j=y;j<y+hh;j++)for(int i=x;i<x+ww;i++)dot(i,j,color);}
        void oval(int x,int y,int ww,int hh,int color){for(int j=y;j<y+hh;j++)for(int i=x;i<x+ww;i++)if(Math.pow((i+.5-x-ww/2.0)/(ww/2.0),2)+Math.pow((j+.5-y-hh/2.0)/(hh/2.0),2)<=1)dot(i,j,color);}
        void poly(int color,int...v){int miny=h,maxy=0,minx=w,maxx=0;for(int i=0;i<v.length;i+=2){minx=Math.min(minx,v[i]);maxx=Math.max(maxx,v[i]);miny=Math.min(miny,v[i+1]);maxy=Math.max(maxy,v[i+1]);}for(int y=miny;y<=maxy;y++)for(int x=minx;x<=maxx;x++){boolean in=false;for(int i=0,j=v.length-2;i<v.length;j=i,i+=2){if((v[i+1]>y)!=(v[j+1]>y)&&x<(double)(v[j]-v[i])*(y-v[i+1])/(v[j+1]-v[i+1])+v[i])in=!in;}if(in)dot(x,y,color);}}
        void line(int x,int y,int xx,int yy,int color){int dx=Math.abs(xx-x),sx=x<xx?1:-1,dy=-Math.abs(yy-y),sy=y<yy?1:-1,e=dx+dy;while(true){dot(x,y,color);if(x==xx&&y==yy)break;int e2=2*e;if(e2>=dy){e+=dy;x+=sx;}if(e2<=dx){e+=dx;y+=sy;}}}
        void eye(int x,int y,int color){box(x,y,3,frame==2?1:2,INK);if(frame!=2){dot(x,y,color);dot(x+1,y,color);}}
        void tooth(int x,int y){poly(BONE,x,y,x+2,y,x,y+3);}
        void texture(int x,int y,int ww,int hh,int color,int seed){for(int j=y;j<y+hh;j+=3)for(int i=x+(j%2);i<x+ww;i+=4)if(i>=0&&j>=0&&i<w&&j<h&&a[j][i]!=0&&(i*7+j*11+seed)%5!=0){dot(i,j,color);dot(i+1,j,color);}}
        int[][] done(){int[][] b=new int[h][w];for(int y=0;y<h;y++)for(int x=0;x<w;x++)if(a[y][x]!=0){b[y][x]=a[y][x];}else if((x>0&&a[y][x-1]!=0)||(x+1<w&&a[y][x+1]!=0)||(y>0&&a[y-1][x]!=0)||(y+1<h&&a[y+1][x]!=0))b[y][x]=INK;return b;}
    }
    public static int[][] mob(int stage,int variant,int frame){
        P p=new P(32,32);int id=Math.floorMod(stage,10)*3+Math.floorMod(variant,3),f=frame&3,b=(f==1?-1:f==3?1:0),s=f<2?0:1;
        p.frame=f;
        int g=c(0x568f63),gh=c(0x9ac77a),gs=c(0x305447),r=c(0xaa5c57),rh=c(0xe49470),rs=c(0x603e51),v=c(0x8168b5),vh=c(0xc1a1e4),vs=c(0x40375e),bl=c(0x426c95),bh=c(0x82c8d1),bs=c(0x293e60),gold=c(0xe6b458);
        switch(id){
        case 0: // rice-cake mimic: lacquer tray, split sweet mouth, syrup tongue
            p.oval(5,25,22,4,rs);p.oval(6,10+b,21,17,BONE);p.oval(8,10+b,16,6,WHITE);p.poly(r,9,18+b,24,17+b,23,25+b,11,25+b);p.box(10,18+b,13,4,INK);for(int i=11;i<24;i+=4)p.tooth(i,18+b);p.poly(rh,17,23+b,22,23+b,24+s,27,19,27);p.eye(9,15+b,rs);p.eye(22,14+b,rs);p.dot(13,12+b,rh);break;
        case 1: // skeletal rat
            p.line(24,23,29,21,rs);p.line(29,21,29,15,rs);p.oval(11,16+b,14,10,BONE);p.oval(5,15+b,12,10,c(0xc5c5b1));p.oval(8,11+b,6,7,BONE);p.oval(9,13+b,3,3,rs);p.poly(BONE,4,20+b,11,18+b,11,25+b,3,24+b);p.eye(6,19+b,rh);for(int x=15;x<24;x+=3)p.line(x,18+b,x-2,23+b,rs);p.box(12+s,25,3,3,BONE);p.box(22-s,25,3,3,BONE);p.tooth(5,24+b);break;
        case 2: // copper cauldron imp, flames and pot feet
            p.poly(gold,8,13,5,4+b,11,9,15,3-b,19,10,24,5+b,23,16);p.poly(rh,10,14,11,8,15,13,19,8,21,16);p.oval(6,14+b,22,14,bs);p.oval(7,13+b,20,5,bl);p.line(9,15+b,24,15+b,bh);p.box(9+s,27,4,3,rs);p.box(21-s,27,4,3,rs);p.poly(rs,6,17,2,18,2,23,6,23);p.poly(rs,27,17,30,18,30,23,27,23);p.eye(11,20+b,gold);p.eye(21,20+b,gold);p.line(15,25+b,20,24+b,gold);break;
        case 3: // root crawler with articulated vine legs
            for(int i=0;i<4;i++){p.line(10+i*4,22,5+i*6,27-s,gs);p.line(5+i*6,27-s,3+i*7,29,gs);}p.poly(gs,7,14+b,14,10+b,23,13+b,27,22,21,26,8,24);p.oval(8,13+b,15,11,g);p.texture(9,14+b,12,9,gh,2);p.poly(gh,11,14+b,8,5,14,8,17,3,19,12);p.eye(9,20+b,gold);p.eye(19,20+b,gold);p.line(11,24,18,24,INK);break;
        case 4: // thorn boar
            p.oval(8,13+b,20,13,gs);p.oval(9,12+b,17,10,g);for(int x=12;x<27;x+=4)p.poly(BONE,x,14+b,x+1,7+(x%3),x+4,15+b);p.oval(3,17+b,12,10,g);p.oval(2,21+b,6,5,rh);p.poly(g,5,18,4,11,10,15);p.eye(5,19+b,gold);p.tooth(8,23+b);p.box(10+s,25,4,4,gs);p.box(23-s,24,4,5,gs);break;
        case 5: // lantern moth, separate scalloped upper/lower wings
            p.poly(gs,14,12+b,5,4-s*2,2,9,4,18,12,20,5,22,9,28,15,23);p.poly(g,18,12+b,27,4-s*2,30,9,28,18,20,20,27,22,23,28,17,23);p.oval(5,9-s,7,8,gold);p.oval(21,9-s,7,8,gold);p.oval(7,11-s,3,4,r);p.oval(23,11-s,3,4,r);p.oval(14,10+b,5,15,rs);p.box(15,15+b,3,7,gold);p.line(15,11+b,12,6,rs);p.line(18,11+b,21,6,rs);p.eye(14,11+b,WHITE);break;
        case 6: // paper ronin
            p.poly(BONE,11,8+b,6,15,11,17,7,24,14,25,15,29,18,25,25,26,22,16,26,14,21,8+b);p.poly(r,13,13+b,22,15,20,23,12,22);p.poly(WHITE,9,10+b,13,4+b,22,8+b,25,12+b);p.line(10,12+b,24,12+b,rs);p.eye(14,13+b,INK);p.line(23,21,29,10+s,bl);p.line(21,23,26,22,gold);p.box(10+s,26,4,3,rs);break;
        case 7: // petal fox
            p.poly(r,18,20+b,26,11-s,29,10,29,19,25,26,17,27);p.poly(rh,20,20+b,27,14,26,23,21,25);p.oval(9,18+b,15,9,r);p.poly(rh,5,20+b,7,10+b,12,14+b,18,11+b,18,22+b,12,26);p.poly(BONE,6,20+b,11,21+b,15,20+b,12,25);p.eye(7,18+b,rs);p.eye(14,18+b,rs);p.box(10+s,26,3,3,rs);p.box(19-s,25,3,4,rs);p.oval(19,5+b,5,3,rh);break;
        case 8: // ribbon mask wisp
            p.poly(vs,11,15+b,23,16+b,23,24,28,27,20,26,16,29,16,24,8,26,11,20);p.poly(r,11,17+b,8,22,3+s,24,6,20);p.oval(9,6+b,15,17,BONE);p.poly(r,10,9+b,13,7+b,12,14+b,10,16+b);p.poly(r,20,8+b,23,10+b,22,16+b,20,14+b);p.eye(12,14+b,INK);p.eye(19,14+b,INK);p.box(15,19+b,4,2,rs);p.poly(BONE,10,8+b,10,2,14,8);p.poly(BONE,20,8+b,24,3,23,12);break;
        case 9: // sporling
            p.box(13,19+b,7,8,BONE);p.box(10+s,26,6,3,vs);p.box(19-s,26,5,3,vs);p.oval(4,8+b,24,14,v);p.oval(5,7+b,22,9,r);p.oval(9,8+b,5,3,BONE);p.oval(20,11+b,4,3,BONE);p.line(7,20+b,25,20+b,vh);p.eye(13,23+b,INK);p.eye(18,23+b,INK);break;
        case 10: // fungal crab
            for(int i=0;i<3;i++){p.line(11,22,4,20+i*4+s,vs);p.line(23,22,29,19+i*4-s,vs);}p.oval(7,14+b,20,12,vs);p.oval(8,12+b,18,10,v);p.oval(13,7+b,10,8,r);p.box(17,10+b,3,3,BONE);p.poly(r,7,19,2,15+s,2,10+s,6,13,8,11,10,17);p.poly(r,25,19,29,15-s,30,10-s,26,13,24,11,22,17);p.eye(12,22+b,gold);p.eye(21,22+b,gold);break;
        case 11: // floating spore iris
            for(int i=0;i<5;i++)p.line(9+i*3,19+b,6+i*5,26+(i%2)*2-s,v);p.oval(5,8+b,24,17,v);p.oval(7,9+b,20,12,vh);p.oval(10,11+b,14,9,BONE);p.oval(14+s,11+b,6,9,r);p.box(16+s,13+b,2,5,INK);p.dot(15+s,12+b,WHITE);p.oval(4,4-b,3,3,rh);p.oval(25,3+b,3,3,rh);p.texture(7,9+b,18,5,v,4);break;
        case 12: // cliff goat
            p.oval(10,16+b,17,10,c(0xa1acb4));p.poly(BONE,7,23,5,17+b,10,10+b,16,13+b,15,22);p.poly(gs,9,13,6,5,8,3,10,9,13,4,15,6,13,14);p.eye(7,17+b,INK);p.poly(BONE,6,21,10,22,9,27);for(int x=12;x<27;x+=10)p.box(x+s,24,3,6,bs);p.poly(bl,17,17,20,13,24,17);break;
        case 13: // basalt knight, shield and chipped sword
            p.box(13,24,4,5,bs);p.box(21,23,4,6,bs);p.poly(bs,12,12+b,23,12+b,27,23,21,26,12,24);p.poly(bl,14,14+b,22,13+b,24,20,15,22);p.poly(bs,13,7+b,22,5+b,26,13+b,14,15+b);p.line(14,12+b,24,11+b,gold);p.poly(bl,5,15,12,13,13,25,8,28,4,24);p.line(7,16,8,24,bh);p.line(28,23,29,8+s,BONE);p.line(25,22,30,22,gold);break;
        case 14: // harpy
            p.poly(bs,13,15+b,6,6-s*2,2,8,4,19,13,22);p.poly(bl,19,15+b,26,6-s*2,30,8,27,21,19,22);for(int i=0;i<3;i++){p.line(4+i*3,10-s,9+i,19,bh);p.line(27-i*3,10-s,23-i,19,bh);}p.oval(12,12+b,9,13,bl);p.oval(12,7+b,8,9,BONE);p.poly(gold,13,12+b,7,15+b,14,16+b);p.eye(13,11+b,INK);p.line(14,24,11+s,29,gold);p.line(19,24,22-s,29,gold);break;
        case 15: scorpion(p,32,f,r,rs,gold);break;
        case 16: // clockwork hound
            p.poly(rs,7,16+b,20,13+b,27,16+b,26,23,12,25,7,21);p.oval(13,16+b,11,8,r);p.oval(16,17+b,6,6,gold);p.dot(18,19+b,rs);p.poly(r,3,13+b,10,12+b,14,19+b,9,24,3,22);p.poly(gold,4,14,5,7,9,13);p.eye(4,17+b,bh);p.box(4,21+b,6,2,INK);p.tooth(5,22+b);p.line(25,17,29,12-s,gold);p.poly(rs,13,23,10+s,29,14+s,29,17,23);p.poly(rs,23,22,25-s,29,28-s,29,27,21);break;
        case 17: // autumn gargoyle
            bat(p,32,f,r,rs,rh);p.poly(gs,13,13,11,7,16,10,21,6,21,15);p.poly(gold,12,12+b,20,11+b,22,20,18,24,13,22);p.eye(13,14+b,INK);p.eye(18,14+b,INK);p.box(13,24,3,5,rs);p.box(20,23,3,6,rs);break;
        case 18: // reef angler
            p.poly(bl,9,14+b,17,11+b,25,14+b,26,25,16,28,7,23,2,25,4,18,1,15);p.oval(9,13+b,17,12,bl);p.poly(bs,17,18+b,27,17+b,27,24+b,17,25+b);for(int x=18;x<27;x+=3)p.tooth(x,18+b);p.eye(18,15+b,bh);p.line(17,13,16,5+b,bh);p.line(16,5+b,23,4+b,bh);p.oval(22,3+b,4,4,gold);p.poly(r,9,14,9,8,17,12);p.texture(10,15,6,8,bh,0);break;
        case 19: // abyss octopod
            for(int i=0;i<4;i++){int x=7+i*5;p.poly(vs,x,19,x+4,19,x+5,26+s,x+2,29,x-2,27,x,25);}p.oval(7,7+b,20,19,v);p.oval(10,8+b,13,10,vh);p.texture(8,12+b,17,10,bl,2);p.eye(10,20+b,bh);p.eye(21,20+b,bh);p.box(15,24+b,4,2,INK);p.line(8,24,6,27-s,bh);p.line(24,23,27,26+s,bh);break;
        case 20: // jelly lantern
            for(int i=0;i<5;i++){int x=7+i*4;p.line(x,18+b,x+2-s,24,bh);p.line(x+2-s,24,x-1+s,29-i%2,vh);}p.oval(4,6+b,25,16,bl);p.oval(7,7+b,18,10,bh);p.oval(12,10+b,10,11,vh);p.oval(15,13+b,4,7,gold);p.line(5,19+b,27,19+b,vh);p.dot(9,11+b,WHITE);p.dot(24,15+b,WHITE);break;
        case 21: // ice armadillo
            p.oval(6,13+b,23,14,bl);p.oval(7,11+b,20,12,bh);for(int i=0;i<4;i++){p.line(11+i*4,12+b,9+i*4,23+b,bs);p.line(12+i*4,12+b,10+i*4,22+b,WHITE);}p.poly(bh,2,22,7,18+b,13,21,10,27,3,27);p.eye(4,23,bs);p.box(13+s,26,4,3,bs);p.box(24-s,25,4,4,bs);p.poly(WHITE,12,12,15,5,18,12);break;
        case 22: // frost fang wolf
            p.poly(bl,8,17+b,22,14+b,27,20,25,25,11,25);p.poly(bh,2,17+b,5,9+b,10,14+b,15,11+b,14,23,6,25,2,22);p.poly(WHITE,3,21+b,11,20+b,9,25,3,24);p.eye(4,17+b,bs);p.tooth(6,23+b);p.poly(bl,24,18,29,10-s,30,20,26,25);p.poly(WHITE,25,15,29,10-s,29,17);p.box(11+s,24,3,6,bs);p.box(23-s,24,3,6,bs);p.poly(WHITE,11,16,15,13,17,20);break;
        case 23: // snow owl
            p.poly(bl,12,13+b,3,7-s*2,2,16,10,24,14,24);p.poly(bl,20,13+b,29,7-s*2,30,16,22,24,18,24);p.oval(10,8+b,14,19,BONE);p.oval(11,7+b,6,10,WHITE);p.oval(17,7+b,6,10,WHITE);p.eye(12,12+b,gold);p.eye(19,12+b,gold);p.poly(gold,15,16+b,19,16+b,17,20+b);p.texture(12,21,10,5,bl,4);p.box(12,27,4,2,gold);p.box(20,27,4,2,gold);break;
        case 24: // cloud golem
            p.oval(4,13+b,12,12,bh);p.oval(17,13+b,12,12,bh);p.oval(8,9+b,17,17,BONE);p.oval(10,4+b,13,12,WHITE);p.oval(6,8+b,10,9,WHITE);p.oval(20,8+b,8,9,BONE);p.eye(11,13+b,bl);p.eye(20,13+b,bl);p.poly(gold,13,18,20,17,17,22);p.oval(8+s,25,7,5,bh);p.oval(20-s,25,7,5,bh);break;
        case 25: // halo sentinel, separate sword and floating armor
            p.oval(6,3+b,21,5,gold);p.oval(9,4+b,15,2,INK);p.poly(bl,10,13+b,23,13+b,25,22,18,26,10,22);p.poly(BONE,12,13+b,20,13+b,21,20,17,23,13,20);p.poly(gold,13,8+b,21,8+b,23,12+b,12,13+b);p.eye(15,11+b,WHITE);p.line(6,24,6,9+s,WHITE);p.line(3,23,9,23,gold);p.poly(bh,12,26,14,30,16,26);p.poly(bh,20,26,22,30,24,26);break;
        case 26: // aster wyvern
            bat(p,32,f,v,vs,vh);p.poly(bl,13,23,13,13+b,8,10+b,5,14+b,10,18+b,10,25,18,28,24,25,28,28,25,22,19,24);p.poly(BONE,8,12+b,9,6+b,12,12+b);p.eye(7,14+b,gold);p.poly(gold,16,19,18,16,20,19,18,22);break;
        case 27: // void maw: split jaws, many teeth and uneven tendrils
            p.oval(5,8+b,24,20,vs);p.poly(v,5,17+b,9,7+b,24,6+b,29,17+b,23,14+b,12,14+b);p.poly(v,6,22+b,12,26+b,25,25+b,29,19+b,29,26,18,30,6,27);p.oval(9,13+b,17,10,INK);for(int x=10;x<26;x+=4){p.tooth(x,13+b);p.poly(BONE,x,23+b,x+2,23+b,x+1,20+b);}p.eye(13,9+b,rh);p.eye(22,9+b,rh);p.line(6,15,2,9-s,v);p.line(27,20,30,16+s,v);break;
        case 28: // obsidian centaur
            p.poly(vs,7,20,23,18,29,22,25,26,9,26);for(int x=9;x<28;x+=6)p.box(x+s,25,2,5,vs);p.poly(bl,8,21,8,12+b,16,11+b,19,21);p.oval(9,5+b,8,9,vs);p.poly(v,9,6+b,9,2,13,6,17,2,17,9);p.eye(10,10+b,rh);p.line(4,28,5,7+s,gold);p.poly(bh,5,8+s,3,11+s,5,3+s,8,10+s);p.line(10,15,5,18,bl);p.poly(v,23,20,29,16,30,20,27,23);break;
        case 29: // eclipse reaper
            p.poly(vs,12,8+b,21,7+b,25,24,28,28,20,27,16,30,11,27,6,28,10,18);p.poly(v,13,11+b,21,12+b,22,23,16,26,12,23);p.oval(12,7+b,10,10,vs);p.oval(14,9+b,6,7,INK);p.eye(15,12+b,rh);p.line(26,28,26,6+s,BONE);p.poly(bl,26,6+s,17,3+s,10,6+s,15,3+s,23,1+s,29,5+s);p.line(20,19,26,17,BONE);p.texture(12,20,9,6,vh,2);break;
        default:break;
        }return p.done();
    }
    private static void scorpion(P p,int n,int f,int shell,int shade,int light){int b=f==1?-1:f==3?1:0;double k=n/32.0;for(int i=0;i<3;i++){p.line((int)(11*k),(int)(21*k),(int)((4+i)*k),(int)((21+i*3+b)*k),shade);p.line((int)(23*k),(int)(21*k),(int)((29-i)*k),(int)((21+i*3-b)*k),shade);}p.poly(shade,(int)(22*k),(int)(19*k),(int)(27*k),(int)(15*k),(int)(28*k),(int)(6*k),(int)(23*k),(int)(3*k),(int)(18*k),(int)(6*k),(int)(21*k),(int)(10*k),(int)(24*k),(int)(8*k),(int)(24*k),(int)(15*k),(int)(20*k),(int)(17*k));p.oval((int)(8*k),(int)(15*k),(int)(17*k),(int)(12*k),shell);for(int i=0;i<4;i++)p.line((int)((11+i*3)*k),(int)(16*k),(int)((10+i*3)*k),(int)(24*k),light);p.poly(shell,(int)(9*k),(int)(21*k),(int)(3*k),(int)((17+b)*k),(int)(2*k),(int)(10*k),(int)(6*k),(int)(13*k),(int)(9*k),(int)(12*k),(int)(12*k),(int)(19*k));p.eye((int)(11*k),(int)(23*k),light);}
    private static void bat(P p,int n,int f,int main,int shade,int hi){int y=(f==1?2:f==3?-2:0),k=n/32;p.poly(shade,15*k,17*k,9*k,(5+y)*k,2*k,(3+y)*k,3*k,(15+y)*k,7*k,13*k,9*k,21*k,13*k,19*k,16*k,25*k);p.poly(main,18*k,17*k,23*k,(5+y)*k,30*k,(3+y)*k,29*k,(15+y)*k,25*k,13*k,23*k,21*k,19*k,19*k,16*k,25*k);p.line(15*k,17*k,3*k,(5+y)*k,hi);p.line(18*k,17*k,29*k,(5+y)*k,hi);p.line(9*k,(7+y)*k,9*k,19*k,hi);p.line(23*k,(7+y)*k,23*k,19*k,hi);}
    public static int[][] midBoss(int stage,int frame){
        P p=new P(48,48);int f=frame&3,b=f==1?-1:f==3?1:0,s=f/2;
        p.frame=f;
        int bark=c(0x72544b),brown=c(0xb47d5b),gold=c(0xf4c574),green=c(0x547f62),mint=c(0xa6c888),blue=c(0x4c7294),ice=c(0xa6d6dc),violet=c(0x745f9f),purple=c(0x403851),red=c(0xb06169);
        switch(Math.floorMod(stage,10)){
        case 0: // butcher boar: hunched hide, cleaver, butcher apron
            p.oval(13,17+b,25,24,bark);p.oval(16,15+b,18,18,brown);p.poly(BONE,18,23,31,24,35,39,16,39);p.box(13+s,39,6,6,bark);p.box(31-s,38,6,7,bark);p.oval(9,10+b,23,17,brown);p.poly(bark,11,15,9,5,18,11);p.poly(bark,26,12,34,7,31,20);p.oval(5,20+b,15,9,red);p.eye(12,17+b,gold);p.tooth(9,26+b);p.poly(BONE,24,25,28,20,28,29,24,31);p.poly(bark,31,23,39,25,40,34,34,35);p.line(39,33,40,15+s,brown);p.poly(ice,37,8+s,45,8+s,45,21+s,39,23+s);p.line(38,10+s,44,10+s,WHITE);p.texture(17,17,15,6,gold,2);p.box(22,32,7,3,red);break;
        case 1: // antlered root stag
            p.oval(14,25+b,25,12,bark);p.poly(brown,12,32,10,21+b,14,14+b,23,15+b,23,30);for(int x=17;x<39;x+=7)p.poly(bark,x,34,x+3,34,x+1+s,45,x-2+s,45);p.poly(mint,11,16,9,5,4,3,9,4,10,1,13,8,16,5,14,13);p.poly(mint,21,16,26,7,24,2,28,5,32,2,29,9,34,9,25,13);p.poly(green,19,28,23,20,29,23,32,18,35,25,39,27);p.eye(13,21+b,gold);p.oval(7,25+b,10,6,brown);p.line(21,28,33,31,mint);p.texture(19,29,16,7,brown,1);break;
        case 2: // bell oni: hanging bronze bell, broad arms and club
            p.poly(purple,13,17+b,34,17+b,39,37,31,42,14,41,9,34);p.oval(13,8+b,23,21,red);p.poly(BONE,16,11,14,2,21,9);p.poly(BONE,29,11,35,3,34,16);p.oval(16,24,18,16,gold);p.line(18,28,32,28,bark);p.line(17,36,33,36,bark);p.oval(22,37,6,7,bark);p.eye(16,17+b,BONE);p.eye(28,17+b,BONE);p.box(20,24+b,9,3,INK);p.tooth(20,23+b);p.tooth(27,23+b);p.poly(red,10,23,5,27,6,36,14,33);p.line(6,33,5,15+s,bark);p.oval(1,10+s,8,15,bark);p.texture(2,12+s,6,10,gold,2);p.box(13+s,41,7,4,purple);p.box(29-s,41,7,4,purple);break;
        case 3: // fungal mantis: cap, chitin thorax, folded sickles
            p.poly(purple,19,22,26,22,31,36,24,40,16,33);p.poly(violet,19,23,25,23,27,34,22,36);p.line(20,34,10+s,43,green);p.line(10+s,43,6+s,45,green);p.line(26,34,35-s,43,green);p.line(35-s,43,40-s,45,green);p.poly(green,18,22,8,18+b,4,24+b,8,34,11,32,9,25,19,27);p.poly(mint,28,22,39,17-b,44,25-b,41,36,37,32,40,25,29,27);p.oval(16,13+b,15,14,green);p.oval(7,7+b,33,13,violet);p.oval(10,5+b,27,10,red);p.oval(14,7+b,6,4,BONE);p.oval(29,9+b,5,3,BONE);p.eye(18,22+b,gold);p.eye(26,22+b,gold);break;
        case 4: // rock cyclops: asymmetric boulder fist
            p.poly(purple,12,18+b,30,13+b,39,28,34,40,15,40,9,29);p.poly(blue,15,17+b,28,14+b,34,29,27,36,13,30);p.poly(brown,12,18,15,7,28,5,34,17,29,24,17,24);p.oval(18,13+b,11,6,BONE);p.oval(22+s,13+b,4,6,red);p.box(23+s,14+b,2,4,INK);p.poly(purple,8,22,2,24,1,37,10,39,16,31);p.poly(blue,3,25,8,23,12,30,8,35,3,34);p.poly(brown,35,24,43,26,46,34,42,39,35,35);p.box(12+s,38,8,7,purple);p.box(29-s,38,8,7,purple);p.line(19,25,22,29,gold);p.line(22,29,19,34,gold);p.texture(17,20,12,17,ice,2);break;
        case 5: // precision clock scorpion with huge winding wheel
            scorpion(p,48,f,brown,bark,gold);p.oval(21,14,15,15,bark);p.oval(23,16,11,11,gold);p.oval(26,19,5,5,blue);p.line(28,21,28,17,BONE);p.line(28,21,31,23,BONE);p.poly(ice,31,11,34,5+b,39,4+b,35,10,38,12,34,15);p.box(17,29,12,3,purple);p.eye(18,31,red);p.eye(27,31,red);break;
        case 6: // angler knight, fish helm and coral lance
            p.poly(blue,15,19+b,33,18+b,36,36,29,41,15,39,11,29);p.poly(ice,18,23+b,28,22+b,31,34,21,37);p.oval(12,8+b,25,20,blue);p.poly(purple,11,17+b,29,15+b,34,24,16,25);for(int x=14;x<30;x+=4)p.tooth(x,17+b);p.eye(26,11+b,gold);p.line(24,9+b,22,3+b,ice);p.line(22,3+b,32,2+b,ice);p.oval(31,1+b,5,5,gold);p.poly(red,13,11,8,5,19,9);p.poly(blue,9,24,4,25,5,38,13,39);p.line(41,43,41,9+s,brown);p.poly(red,41,15+s,37,7+s,41,10+s,43,5+s,45,11+s);p.box(16+s,39,6,6,purple);p.box(29-s,39,6,6,purple);break;
        case 7: // walrus, tusks and crystal mantle
            p.oval(7,20+b,34,22,blue);p.oval(13,10+b,26,24,ice);p.oval(8,23+b,23,11,BONE);p.oval(9,25+b,9,4,brown);p.poly(BONE,10,30+b,15,30+b,15,41,11,45,12,36);p.poly(WHITE,25,29+b,29,29+b,27,40,23,43,25,35);p.eye(15,20+b,purple);p.eye(29,19+b,purple);p.poly(ice,9,24,4,17,12,19,13,10,18,18,23,8,26,17,34,12,36,24);p.poly(blue,6,35,2+s,42,13,43,17,36);p.poly(blue,32,36,38,44,46-s,42,41,35);p.texture(18,13,15,10,WHITE,2);break;
        case 8: // sun griffin
            p.poly(brown,21,25,30,7+b,42,2+b,44,18,38,15,36,27,27,34);p.poly(gold,23,23,30,10+b,39,5+b,36,17,32,16,29,26);for(int i=0;i<4;i++)p.line(30+i*3,9+b,25+i*3,26,BONE);p.oval(12,25,26,13,brown);p.oval(10,12+b,14,17,BONE);p.poly(gold,11,18+b,3,22+b,12,24+b);p.poly(BONE,12,14,15,4,17,12,23,5,23,17);p.eye(13,17+b,purple);p.poly(gold,12,33,11+s,44,16+s,44,18,33);p.poly(brown,29,34,32-s,43,39-s,43,35,38);p.line(35,30,44,29,gold);p.line(44,29,45,22+b,gold);break;
        case 9: // three headed chimera, articulated serpent tail
            p.oval(12,23,27,15,purple);p.poly(violet,10,17+b,17,12+b,24,18+b,22,32,13,32);p.oval(4,17+b,16,13,brown);p.poly(brown,7,21,3,11,11,16,16,11,18,21);p.oval(20,9-b,14,14,violet);p.poly(BONE,22,12,21,3,26,10);p.poly(BONE,30,12,35,4,33,17);p.eye(7,22+b,gold);p.eye(14,22+b,gold);p.eye(23,16-b,red);p.eye(29,16-b,red);p.oval(30,20+b,11,10,green);p.eye(32,23+b,BONE);p.poly(green,36,31,42,25,44,16,39,13,42,9,46,12,46,26,40,37);p.box(13+s,36,5,9,purple);p.box(29-s,36,5,9,purple);p.texture(15,27,18,8,red,3);break;
        default:break;
        }return p.done();
    }
    public static int[][] boss(int stage,int frame){
        P p=new P(64,64);int f=frame&3,b=f==1?-1:f==3?1:0,s=f/2;
        p.frame=f;
        int dark=c(0x343047),red=c(0x9f4d56),hi=c(0xe18c70),gold=c(0xf1bd69),wood=c(0x705244),leaf=c(0x71916a),mint=c(0xb5cb82),blue=c(0x476d91),ice=c(0x99c7d9),violet=c(0x7b62aa);
        switch(Math.floorMod(stage,10)){
        case 0: // hunger ogre: overhung mouth, bone crown and iron shackles
            p.oval(12,22+b,42,31,red);p.oval(17,22+b,31,24,hi);p.poly(red,15,24,5,29,3,46,12,48,19,38);p.poly(red,48,25,58,31,61,47,51,49,45,38);p.box(6,41,8,5,dark);p.box(51,41,8,5,dark);p.poly(red,17,49,15+s,60,26+s,60,29,49);p.poly(red,39,48,39-s,60,50-s,60,48,48);p.oval(14,12+b,37,25,red);p.poly(BONE,16,15,12,5,22,12,28,3,34,12,46,5,45,17);p.eye(20,20+b,gold);p.eye(39,20+b,gold);p.oval(18,26+b,30,15,dark);for(int x=21;x<46;x+=5){p.tooth(x,27+b);p.poly(BONE,x,38+b,x+3,38+b,x+1,34+b);}p.oval(27,35+b,15,5,red);p.texture(20,44,25,7,red,0);p.oval(30,45,5,4,dark);break;
        case 1: // ancient ent, natural twisted branching crown
            p.poly(wood,18,28,23,14+b,40,13+b,48,35,44,50,52,59,40,58,33,53,25,60,12,60,19,48);p.poly(leaf,23,27,29,20,36,21,40,38,33,51,23,48);p.poly(wood,19,30,9,25,4,32,3,45,8,43,12,35,19,40);p.poly(wood,44,29,52,22,58,28,61,43,56,46,54,33,46,39);p.poly(wood,24,20,15,13,11,3,17,10,22,9,24,2,28,13,33,15,39,7,40,1,44,9,50,7,55,2,52,13,44,20);p.oval(7,7+b,22,12,leaf);p.oval(33,7-b,25,13,leaf);p.oval(20,2+b,24,13,mint);p.eye(24,29+b,gold);p.eye(37,29+b,gold);p.poly(dark,26,39,39,37,35,44,29,44);p.texture(22,18,21,32,wood,4);p.line(32,45,29,54,gold);break;
        case 2: // nine tail fox, halo fan of individually jointed tails
            int[][] tips={{17,5},{26,2},{36,2},{46,5},{55,11},{61,21},{61,33},{58,46},{49,56}};
            for(int i=0;i<9;i++){
                int x=tips[i][0],y=tips[i][1]+(i%2==0?b:-b);double dx=x-35,dy=y-41,len=Math.sqrt(dx*dx+dy*dy),nx=-dy/len,ny=dx/len;
                int mx=(int)(35+dx*.62),my=(int)(41+dy*.62),tx=(int)(x-dx/len*7),ty=(int)(y-dy/len*7);
                p.poly(dark,33,43,mx-(int)(nx*5),my-(int)(ny*5),x-(int)(nx*2),y-(int)(ny*2),x,y-1,x+(int)(nx*2),y+(int)(ny*2),mx+(int)(nx*5),my+(int)(ny*5),38,43);
                p.poly(i%2==0?red:hi,35,42,mx-(int)(nx*4),my-(int)(ny*4),x,y,mx+(int)(nx*4),my+(int)(ny*4),37,42);
                p.poly(BONE,tx-(int)(nx*2),ty-(int)(ny*2),x,y,tx+(int)(nx*2),ty+(int)(ny*2));
            }
            p.oval(19,31+b,29,18,red);p.poly(hi,14,33+b,16,17+b,24,24+b,34,17+b,36,36,26,45);p.poly(BONE,15,32+b,24,35+b,34,31+b,28,43,22,43);p.poly(dark,18,22+b,19,28+b,22,26+b);p.poly(dark,29,23+b,32,21+b,31,28+b);p.eye(18,30+b,gold);p.eye(29,30+b,gold);p.dot(24,37+b,dark);p.box(23+s,46,5,10,dark);p.box(41-s,44,5,11,dark);p.oval(26,24+b,4,3,gold);break;
        case 3: // spore matriarch: layered cap, hanging gills and root skirt
            for(int i=0;i<6;i++)p.poly(dark,18+i*5,38,24+i*4,38,25+i*5,58,20+i*5,60,14+i*5,57);p.oval(17,28+b,33,24,violet);p.oval(21,32+b,23,16,hi);p.oval(8,20+b,48,16,dark);p.oval(5,13+b,54,19,violet);p.oval(11,6+b,43,19,red);p.oval(18,4+b,29,12,hi);for(int i=0;i<8;i++)p.line(13+i*5,27+b,17+i*4,34+b,BONE);p.oval(15,14+b,8,5,BONE);p.oval(35,10+b,7,4,BONE);p.oval(47,20+b,6,4,BONE);p.eye(24,38+b,gold);p.eye(38,38+b,gold);p.poly(dark,27,44,38,44,35,49,30,49);p.poly(violet,15,36,5,41+s,2,49,8,50,12,44,20,44);p.poly(violet,47,36,57,41-s,61,48,57,51,51,44,43,43);break;
        case 4: // thunder roc: enormous stepped primary feathers
            p.poly(dark,27,29,15,9+b,3,3+b,2,24,8,20,9,32,15,28,19,40,29,43);p.poly(blue,35,29,47,9-b,61,3-b,61,24,55,20,54,32,48,28,44,40,34,43);for(int i=0;i<5;i++){p.line(5+i*4,9+i*3+b,18+i*3,36,ice);p.line(59-i*4,9+i*3-b,46-i*3,36,ice);}p.oval(22,25+b,22,25,blue);p.poly(BONE,24,23+b,26,12+b,38,13+b,42,27,35,35,25,31);p.poly(gold,26,22+b,16,27+b,27,30+b);p.eye(28,20+b,dark);p.poly(gold,28,14,29,4,33,10,38,3,38,16);p.poly(ice,25,45,23,58,31,54,33,60,37,51,42,54,39,43);p.line(26,48,20+s,55,gold);p.line(38,48,45-s,55,gold);break;
        case 5: // iron citadel golem: crenelated shoulders and furnace gate
            p.poly(dark,15,24,48,24,52,49,44,54,19,54,11,44);p.box(17,19+b,29,26,blue);p.box(22,26+b,20,25,wood);p.poly(dark,24,49,24,33+b,28,29+b,35,29+b,39,33+b,39,49);p.poly(red,26,47,27,35+b,31,32+b,36,36+b,37,47);p.poly(gold,29,45,30,37+b,33,41,35,37,35,47);for(int x=25;x<39;x+=4)p.box(x,33+b,1,17,blue);p.box(4,18+b,13,25,blue);p.box(48,18+b,12,25,blue);for(int x=4;x<61;x+=7)if(x<17||x>47)p.box(x,13+b,4,8,ice);p.box(5,40,13,9,dark);p.box(48,40,13,9,dark);p.box(15+s,52,13,9,dark);p.box(38-s,52,13,9,dark);p.box(23,10+b,19,15,ice);p.box(26,17+b,13,3,dark);p.box(27,17+b,4,2,gold);p.box(35,17+b,4,2,gold);p.line(20,23,44,23,BONE);p.texture(5,24,9,13,ice,2);p.texture(50,24,9,13,ice,1);break;
        case 6: // abyss leviathan: sinuous body and huge forward jaws
            p.poly(dark,21,35,38,28,48,33,55,29,55,18,49,15,45,22,41,16,48,7,58,9,62,19,61,34,53,44,36,45,26,52,15,49);p.poly(blue,22,35,40,33,50,37,58,31,56,40,47,46,29,47,22,51,16,47);p.poly(ice,12,29+b,21,18+b,35,22+b,37,33,27,41,11,40,3,34,5,26);p.poly(dark,4,31+b,21,28+b,31,32+b,26,42,7,40);for(int x=7;x<27;x+=4)p.tooth(x,31+b);p.poly(blue,6,40,24,43,33,38,28,48,15,50,4,44);p.eye(16,25+b,gold);p.poly(violet,23,22,27,10,34,20,42,17,39,28);p.poly(ice,33,44,40,54,29,53,23,47);p.line(15,24,11,13+b,ice);p.oval(7,9+b,6,6,gold);p.texture(31,34,24,10,ice,1);break;
        case 7: // glacial mammoth: towering ice shoulder, sweeping ivory tusks
            p.oval(16,20+b,43,29,blue);p.poly(ice,18,29,19,12+b,25,18+b,31,5+b,37,18+b,45,11+b,48,24,56,23,56,36);p.oval(6,23+b,27,25,blue);p.oval(8,25+b,18,17,ice);p.poly(blue,8,33+b,4,42,5,54,12,58,19,53,18,48,13,51,11,47,15,36);p.poly(BONE,16,38,20,37,24,48,30,48,34,44,34,51,29,55,22,54,18,48);p.poly(WHITE,8,38,11,38,10,45,5,47,3,43,3,50,9,52,14,47,14,39);p.eye(13,30+b,dark);p.oval(23,28+b,10,13,dark);p.oval(25,29+b,7,9,blue);p.box(23+s,46,8,14,blue);p.box(46-s,44,9,16,blue);p.box(23+s,57,8,3,ice);p.box(46-s,57,9,3,ice);p.texture(20,20,32,13,BONE,3);break;
        case 8: // astral dragon: starlit wings and long serpentine neck
            dragon(p,f,false);break;
        case 9: // eclipse sovereign: crescent crown, floating robes and orbit blades
            // A broken eclipse ring remains open to the background between its fragments.
            p.oval(10,2+b,45,40,gold);p.oval(13,4+b,39,35,0);
            p.poly(0,5,10,27,9,22,16,3,19);p.poly(0,43,32,60,29,60,38,48,42);
            p.poly(BONE,14,6+b,18,3+b,18,8+b);p.poly(gold,49,37+b,56,34+b,54,40+b);
            p.poly(dark,25,24+b,39,24+b,43,40,49,57,40,55,34,61,28,56,18,59,22,42);
            p.poly(violet,28,27,37,27,41,46,34,55,26,48);
            // Three separated pairs: raised, horizontal and lowered. Clear gaps expose the halo.
            p.poly(blue,27,27,22,26,17,19+b,11,17+b,9,20+b,15,23+b,20,31,27,32);
            p.poly(blue,24,33,16,32,9,29+b,6,32+b,14,36,24,38);
            p.poly(blue,25,40,20,40,15,46+b,9,47+b,10,51+b,18,50,25,45);
            p.poly(blue,38,27,43,25,48,18-b,54,16-b,56,19-b,50,22-b,45,30,38,32);
            p.poly(blue,41,33,48,32,55,29-b,58,32-b,50,36,41,38);
            p.poly(blue,40,40,45,40,50,46-b,56,47-b,55,51-b,47,50,40,45);
            p.box(8,17+b,4,4,BONE);p.box(5,29+b,4,3,BONE);p.box(7,47+b,4,4,BONE);
            p.box(54,16-b,4,4,BONE);p.box(56,29-b,4,3,BONE);p.box(55,47-b,4,4,BONE);
            p.line(16,22+b,21,28,ice);p.line(15,34,22,35,ice);p.line(16,48,21,43,ice);
            p.line(48,21-b,43,27,ice);p.line(49,34,43,35,ice);p.line(49,48,44,43,ice);
            p.poly(BONE,25,15+b,40,15+b,41,25+b,34,30,26,25);
            p.poly(gold,25,17,22,5,29,12,33,3,36,12,44,5,40,19);p.poly(0,31,5,34,5,33,10);
            p.box(28,22+b,10,2,dark);p.dot(28,22+b,red);p.dot(36,22+b,red);
            p.poly(ice,29,34,34,30,39,34,40,40,34,45,28,40);
            p.poly(violet,30,34,34,32,38,35,38,40,34,43,30,40);
            p.oval(31,34,6,8,INK);p.dot(f==2?35:32,36,WHITE);p.dot(35,40,gold);
            p.texture(27,47,13,6,ice,2);break;
        default:break;
        }return p.done();
    }
    private static void dragon(P p,int f,boolean unused){
        int b=f==1?-1:f==3?1:0, wing=f==1?-2:f==3?2:0;
        int shade=c(0x343453),scale=c(0x6465a8),hi=c(0xb7afe5),mem=c(0x49477e),star=c(0xffdb8c);
        p.poly(shade,31,32,26,14+wing,15,3+wing,12,20,18,17,20,29,25,27,28,37);p.poly(mem,33,33,42,12-wing,58,3-wing,60,24,54,20,50,33,45,28,39,40);p.line(33,32,44,12-wing,hi);p.line(44,12-wing,58,4-wing,hi);p.line(44,12-wing,50,31,hi);p.line(44,12-wing,59,23,hi);p.line(30,32,25,15+wing,hi);p.line(25,15+wing,15,4+wing,hi);p.line(25,15+wing,20,28,hi);
        p.poly(shade,29,37,43,33,49,41,55,42,59,38,59,47,52,52,39,48,31,48);p.poly(scale,29,34,42,33,47,39,43,47,30,48,23,40,22,26,17,22,10,23,6,19,8,14+b,19,12+b,28,20,29,30);p.poly(hi,23,26,26,30,26,39,33,44,39,45,33,48,24,43,21,34);for(int i=0;i<5;i++)p.line(23,28+i*3,27,29+i*3,shade);p.poly(scale,10,15+b,7,7+b,13,13+b,18,5+b,18,13+b,25,17,17,21,8,21);p.eye(11,16+b,star);p.box(7,21+b,10,2,shade);p.tooth(9,22+b);p.poly(scale,28,43,23+s(f),55,18+s(f),57,29,57,34,47);p.poly(scale,40,44,43-s(f),55,37-s(f),58,49,58,48,48);p.line(20+s(f),56,27,56,BONE);p.line(40-s(f),57,47,57,BONE);p.texture(29,35,14,8,hi,f);p.poly(star,33,35,35,31,37,35,41,36,37,38,35,42,33,38,29,36);p.poly(BONE,14,13+b,12,5+b,15,7+b,18,14+b);p.poly(hi,19,14+b,22,6+b,24,5+b,23,15+b);
        for(int i=0;i<5;i++){p.line(25+i,28+i*3,29+i*2,27+i*3,shade);p.line(26+i,29+i*3,30+i*2,28+i*3,hi);}
        p.poly(hi,29,34,34,29,40,33,42,39,36,44,30,40);p.poly(star,31,34,35,31,39,34,39,39,35,42,31,39);p.poly(WHITE,34,34,36,33,38,36,35,40,33,37);
        p.line(9,16+b,14,15+b,shade);p.eye(10,16+b,star);p.dot(52,13-wing,star);p.dot(19,13+wing,star);
    }
    private static int s(int f){return (f&2)==0?0:1;}
    /** Infernal raid dragon: a 112 x 88 canvas with a jointed left-facing silhouette. */
    public static int[][] raidDragon(int frame){
        P p=new P(112,88);int f=frame&3,b=f==1?-1:f==3?1:0,w=f==1?-3:f==3?3:0;
        int black=c(0x302638),shadow=c(0x4d3042),scale=c(0x873f4b),ridge=c(0xbf6554),light=c(0xe49c69),wing=c(0x642f46),mem=c(0x994754),bone=c(0xe9cf9b),gold=c(0xffc56a),fire=c(0xff743f);
        // Far wing. Its shoulder joins the upper back and each finger carries a membrane lobe.
        p.poly(black,55,48,43,27+w,29,11+w,24,4+w,25,24+w,31,21+w,35,36+w,40,33+w,46,48,52,55);
        p.poly(wing,54,45,42,26+w,27,8+w,29,20+w,34,18+w,38,33+w,42,30+w,47,44);
        p.line(54,46,42,25+w,ridge);p.line(42,25+w,26,6+w,ridge);p.line(42,25+w,37,33+w,ridge);p.line(42,25+w,30,21+w,ridge);
        // Curling segmented tail behind the hocks, with a hooked spade tip.
        p.poly(black,73,57,85,60,93,68,100,68,105,62,104,53,99,50,99,42,105,43,110,52,110,66,104,75,93,78,81,72,69,70);
        p.poly(scale,76,61,86,64,94,72,102,71,107,64,107,55,102,49,104,46,108,53,108,65,103,73,94,75,84,70,73,69);
        p.poly(light,99,48,96,42,101,44,105,39,105,46,109,46,106,51);
        for(int i=0;i<5;i++){int x=82+i*4,y=66+(i<3?i*2:4-(i-3)*3);p.line(x,y,x-2,y+5,black);p.line(x+1,y,x,y+3,ridge);}p.line(107,55,105,60,ridge);p.line(105,67,102,69,ridge);
        // Massive chest, curved neck and the reinforced belly.
        p.poly(black,38,37+b,42,29+b,54,31+b,64,43,77,42,86,50,87,65,77,72,58,69,46,60,40,48);
        p.poly(scale,39,35+b,45,31+b,53,34+b,57,44,72,44,82,50,84,61,77,68,60,65,49,57,43,46);
        p.poly(ridge,44,34+b,49,35+b,50,45,57,54,67,61,74,64,64,66,53,59,46,51,41,41);
        p.poly(bone,46,38+b,48,43,51,48,56,53,61,55,60,60,53,56,47,50,43,43);
        for(int i=0;i<5;i++)p.line(44+i*3,43+i*3,48+i*3,42+i*3,shadow);
        // Molten core inset in a plated breast, pulses through four distinct colors/shapes.
        p.poly(black,57,45,65,43,73,49,72,58,65,62,58,57);
        p.poly(gold,60,47,65,45,70,49,70,56,65,59,60,55);
        p.poly(fire,62,48+b,66,47,69,51,67,56,63,57,61,53);
        p.poly(f==1?WHITE:light,64,49,66,48,67,52,65,56,63,53);
        // Rear and forward legs form bent hocks with firmly planted clawed feet.
        p.poly(black,73,57,82,59,79,70,84,77,83,82,68,82,66,78,72,74,68,66);
        p.poly(scale,74,59,79,60,76,70,81,77,78,79,69,79,75,74,72,66);
        p.poly(black,51,56,59,60,57,69,52,75,53+s(f),79,48+s(f),83,35+s(f),83,34+s(f),79,43,76,45,67);
        p.poly(scale,51,59,55,61,53,69,48,75,49+s(f),80,37+s(f),80,45,76,48,67);
        p.poly(ridge,74,61,78,61,75,69,72,67);p.poly(ridge,49,64,53,62,50,70,46,74);
        for(int i=0;i<3;i++){p.poly(bone,36+i*5+s(f),79,39+i*5+s(f),79,36+i*5+s(f),83);p.poly(bone,69+i*5,78,72+i*5,78,69+i*5,82);}
        // Long swept head: swept horns, cheek plate, brow, open jaw, and double fang rows.
        p.poly(black,40,39+b,32,35+b,19,36+b,10,32+b,8,25+b,18,20+b,28,20+b,34,14+b,43,20+b,47,30+b);
        p.poly(scale,40,35+b,31,32+b,20,33+b,12,30+b,11,26+b,20,23+b,29,23+b,35,17+b,41,22+b,44,30+b);
        p.poly(ridge,15,24+b,23,20+b,34,20+b,38,25+b,26,26+b,20,28+b,11,28+b);
        p.poly(bone,29,22+b,24,12+b,21,8+b,26,9+b,33,15+b,36,21+b);
        p.poly(bone,37,20+b,40,10+b,48,5+b,45,13+b,42,24+b);
        p.line(27,12+b,32,18+b,light);p.line(43,12+b,46,7+b,light);
        p.poly(black,18,27+b,28,25+b,32,26+b,28,29+b,19,30+b);
        p.box(19,26+b,9,3,black);p.line(20,27+b,26,26+b,gold);p.box(23,26+b,1,3,fire);p.dot(21,27+b,WHITE);p.line(19,24+b,28,23+b,light);
        p.poly(black,11,31+b,24,32+b,34,30+b,31,38+b,22,41+b,12,37+b);
        p.poly(scale,12,37+b,23,39+b,32,35+b,31,40+b,22,43+b,12,39+b);
        p.poly(bone,13,32+b,16,32+b,15,37+b);p.poly(bone,22,33+b,26,33+b,24,39+b);p.poly(bone,29,32+b,32,31+b,29,36+b);
        p.poly(bone,16,39+b,19,39+b,18,36+b);p.poly(bone,26,38+b,29,37+b,27,35+b);
        p.box(10,28+b,3,2,black);p.poly(light,34,27+b,39,24+b,42,30+b,37,34+b);
        p.line(35,29+b,40,28+b,shadow);p.line(35,31+b,39,30+b,shadow);
        // Back spikes and layered scale clusters; these follow the arched spine.
        p.poly(bone,48,34,49,25,55,35);p.poly(bone,56,40,59,31,63,43);p.poly(bone,70,45,75,36,78,47);p.poly(bone,80,49,87,44,85,56);
        p.texture(53,36,9,7,light,2);p.texture(74,49,8,13,ridge,3);p.texture(39,30+b,5,10,ridge,1);
        // The forward arm folds at its elbow; three small ivory claws hang below the fist.
        p.poly(black,55,48,59,52,55,58+b,47,59+b,43,63+b,37,62+b,39,56+b,49,54+b);
        p.poly(scale,54,50,56,52,53,56+b,45,57+b,42,60+b,39,60+b,41,57+b,50,55+b);
        p.poly(ridge,52,50,55,51,51,55+b,47,55+b);
        p.poly(bone,39,60+b,41,60+b,39,64+b);p.poly(bone,42,60+b,44,59+b,42,63+b);p.poly(bone,45,58+b,47,58+b,45,62+b);
        // Interlocking shoulder and hip plates catch the warm light along their top edges.
        p.poly(shadow,73,52,78,50,82,54,80,58,75,57);p.line(74,52,78,51,light);p.line(78,51,81,54,ridge);
        p.poly(shadow,74,58,79,57,81,61,78,64,74,62);p.line(75,58,79,58,ridge);
        p.poly(shadow,48,61,52,59,55,62,53,66,49,66);p.line(49,61,52,60,light);
        p.poly(shadow,35,23+b,39,21+b,43,25+b,41,28+b,36,27+b);p.line(36,23+b,39,22+b,light);
        // Near bat wing: translucent-looking two-tone cells, long leading edge and hooked thumb.
        p.poly(black,64,48,67,29-w,80,10-w,99,3-w,103,23-w,96,20-w,91,38,84,32,79,48,72,43,67,54);
        p.poly(wing,66,44,70,29-w,81,13-w,98,6-w,100,21-w,94,17-w,89,34,84,29,77,44,73,39,68,48);
        p.poly(mem,71,30-w,81,16-w,96,8-w,91,22-w,85,28,79,39,76,35);
        p.poly(scale,81,16-w,85,26,89,32,93,19-w,97,19-w,97,9-w);
        p.line(65,49,70,29-w,ridge);p.line(70,29-w,81,12-w,light);p.line(81,12-w,99,4-w,light);p.line(81,12-w,102,23-w,ridge);p.line(81,12-w,90,36,ridge);p.line(81,12-w,79,46,ridge);p.line(81,12-w,72,41,ridge);
        p.poly(bone,79,13-w,78,6-w,82,3-w,82,9-w,86,9-w,82,15-w);
        p.line(85,18-w,94,12-w,light);p.line(76,28-w,78,21-w,light);
        p.poly(black,85,29,86,23-w,88,24-w,90,34,89,36,87,31);p.line(81,13-w,86,28,ridge);p.line(81,13-w,75,38,light);
        p.poly(mem,78,29,80,23-w,82,27,79,35);p.line(84,19-w,89,23-w,light);
        return p.done();
    }
}
