/*
 * GameState：游戏规则和状态；由 GameView 的绘制线程逐帧调用。
 * 包含原版四种敌机、Boss、五种道具、射击方式、动态难度与碰撞计分。
 */
package com.example.aircraftwar2026;

import java.util.ArrayList;
import java.util.Iterator;
import java.util.List;
import java.util.Random;

class GameState {
    static final float WIDTH=512, HEIGHT=768, HERO_W=76, HERO_H=62, ENEMY_W=64, ENEMY_H=52, BULLET_W=12, BULLET_H=25;
    static final int MOB=0, ELITE=1, PLUS=2, PRO=3, BOSS=4;
    static final int BLOOD=0, SPREAD=1, CIRCLE=2, BOMB=3, FREEZE=4;
    static final int HERO_MAX_HP=100;
    static class Enemy {
        float x,y,vx,vy,freeze,slow; int hp; final int type; final boolean elite,boss;
        Enemy(float x,float y,boolean elite) { this(x,y,elite?ELITE:MOB,1,0); }
        Enemy(float x,float y,boolean elite,boolean boss) { this(x,y,boss?BOSS:elite?ELITE:MOB,1,0); }
        Enemy(float x,float y,int type,float scale,int level) {
            this.x=x; this.y=y; this.type=type; elite=type!=MOB; boss=type==BOSS;
            int[] health={30,60,80,100,300}; hp=(int)(health[type]*(boss?1:scale))+(boss?level*50:0);
            vy=(type==MOB?250:type==ELITE?200:type==PLUS||type==PRO?125:0)*scale;
            vx=type==PLUS||type==PRO?150:type==BOSS?75:0;
        }
        int points() { return new int[]{10,15,20,25,150}[type]; }
    }
    static class Bullet {
        float x,y,vx,vy,freeze; int power; final boolean friendly;
        Bullet(float x,float y,boolean friendly) { this(x,y,0,friendly?-250:375,friendly?30:15,friendly); }
        Bullet(float x,float y,float vx,float vy,int power,boolean friendly) { this.x=x; this.y=y; this.vx=vx; this.vy=vy; this.power=power; this.friendly=friendly; }
    }
    static class Supply {
        float x,y; final int type;
        Supply(float x,float y) { this(x,y,BLOOD); }
        Supply(float x,float y,int type) { this.x=x; this.y=y; this.type=type; }
    }
    final List<Enemy> enemies=new ArrayList<>();
    final List<Bullet> bullets=new ArrayList<>();
    final List<Supply> supplies=new ArrayList<>();
    private final Random random;
    float heroX=WIDTH/2, heroY=HEIGHT-75;
    int hp=HERO_MAX_HP, score;
    boolean gameOver;
    private float spawnTimer,shootTimer,enemyShootTimer,elapsed,levelTimer,powerTimer;
    private float spawnCycle,shootCycle,enemyCycle,speedMultiplier=1,hpMultiplier=1;
    private int powerMode, difficultyLevel, nextBossScore;
    final String difficulty;
    boolean bossActive, hitEvent, supplyEvent, explosionEvent, bossChanged, gameOverEvent;
    GameState(Random random) { this(random,"normal"); }
    GameState(Random random,String difficulty) {
        this.random=random; this.difficulty="easy".equals(difficulty)||"hard".equals(difficulty)?difficulty:"normal";
        boolean easy="easy".equals(this.difficulty), hard="hard".equals(this.difficulty);
        spawnCycle=easy?1f:hard?0.6f:0.8f; shootCycle=easy?0.6f:hard?1f:0.8f; enemyCycle=easy?1.2f:hard?0.8f:1f;
        nextBossScore=easy?Integer.MAX_VALUE:hard?400:500;
    }
    void moveHero(float x,float y) { heroX=Math.max(HERO_W/2,Math.min(WIDTH-HERO_W/2,x)); heroY=Math.max(HERO_H/2,Math.min(HEIGHT-HERO_H/2,y)); }
    // 根据原版周期更新敌机生成、射击、碰撞和道具；时间单位为秒。
    void update(float dt) {
        if(gameOver) return;
        elapsed+=dt; spawnTimer+=dt; shootTimer+=dt; enemyShootTimer+=dt;
        if(powerTimer>0) { powerTimer-=dt; if(powerTimer<=0) powerMode=0; }
        if(!"easy".equals(difficulty)) {
            levelTimer+=dt; float interval="hard".equals(difficulty)?15:20;
            if(levelTimer>=interval) { levelTimer-=interval; difficultyLevel++; spawnCycle=Math.max(0.32f,spawnCycle*0.9f); speedMultiplier*=1.1f; hpMultiplier*=1.15f;
                if("hard".equals(difficulty)) { shootCycle=Math.min(1.6f,shootCycle*1.1f); enemyCycle=Math.max(0.4f,enemyCycle*0.9f); }
            }
        }
        int max="easy".equals(difficulty)?3:"hard".equals(difficulty)?7:5;
        if(!bossActive&&score>=nextBossScore) { Enemy e=new Enemy(WIDTH/2,100,BOSS,1,"hard".equals(difficulty)?difficultyLevel:0); e.vx=random.nextBoolean()?75:-75; enemies.add(e); bossActive=true; bossChanged=true; nextBossScore+=700; }
        if(spawnTimer>=spawnCycle) { spawnTimer-=spawnCycle; if(enemies.size()<max) spawnEnemy(); }
        // 英雄机以原来三倍的频率射击，困难模式仍会按动态难度逐步变慢。
        float heroShootInterval=shootCycle/3f;
        if(shootTimer>=heroShootInterval) { shootTimer-=heroShootInterval; shootHero(); }
        if(enemyShootTimer>=enemyCycle) { enemyShootTimer-=enemyCycle; for(Enemy e:enemies) if(e.type!=MOB && e.freeze<=0) shootEnemy(e); }
        for(Enemy e:enemies) {
            if(e.freeze>0) { e.freeze=Math.max(0,e.freeze-dt); continue; }
            if(e.slow>0) e.slow=Math.max(0,e.slow-dt);
            e.x+=e.vx*dt; e.y+=e.vy*dt*(e.slow>0?0.3f:1);
            if(e.x<ENEMY_W/2 || e.x>WIDTH-ENEMY_W/2) { e.x=Math.max(ENEMY_W/2,Math.min(WIDTH-ENEMY_W/2,e.x)); e.vx=-e.vx; }
        }
        for(Bullet b:bullets) { if(b.freeze>0) b.freeze=Math.max(0,b.freeze-dt); else { b.x+=b.vx*dt; b.y+=b.vy*dt; } }
        for(Iterator<Bullet> it=bullets.iterator();it.hasNext();) {
            Bullet b=it.next(); if(b.x < -BULLET_W || b.x>WIDTH+BULLET_W || b.y < -BULLET_H || b.y>HEIGHT+BULLET_H) { it.remove(); continue; }
            if(b.friendly) {
                for(Iterator<Enemy> ei=enemies.iterator();ei.hasNext();) { Enemy e=ei.next();
                    if(overlap(b.x,b.y,BULLET_W,BULLET_H,e.x,e.y,ENEMY_W,ENEMY_H/2)) {
                        e.hp-=b.power; hitEvent=true; if(e.hp<=0) { enemyDestroyed(e,true); ei.remove(); } it.remove(); break;
                    }
                }
            } else if(overlap(b.x,b.y,BULLET_W,BULLET_H,heroX,heroY,HERO_W,HERO_H/2)) { hp-=b.power; hitEvent=true; it.remove(); }
        }
        for(Iterator<Enemy> it=enemies.iterator();it.hasNext();) { Enemy e=it.next();
            if(e.y-ENEMY_H/2>HEIGHT) { it.remove(); continue; }
            if(overlap(heroX,heroY,HERO_W,HERO_H/2,e.x,e.y,ENEMY_W,ENEMY_H/2)) { hp-=HERO_MAX_HP/2; explosionEvent=true; if(e.boss){bossActive=false;bossChanged=true;} it.remove(); }
        }
        for(Iterator<Supply> it=supplies.iterator();it.hasNext();) { Supply s=it.next(); s.y+=125*dt;
            if(s.y>HEIGHT+24) it.remove();
            else if(overlap(heroX,heroY,HERO_W,HERO_H/2,s.x,s.y,32,32)) { activate(s.type); it.remove(); }
        }
        if(hp<=0) { hp=0; gameOver=true; gameOverEvent=true; }
    }
    private void spawnEnemy() {
        float p=random.nextFloat(); boolean easy="easy".equals(difficulty),hard="hard".equals(difficulty);
        float mob=easy?0.9f:hard?0.5f:0.7f, elite=easy?0.1f:hard?0.25f:0.2f, plus=easy?0:hard?0.15f:0.08f;
        int phase=(int)(elapsed/10)%3;
        int type=p<mob?MOB:p<mob+elite?(phase==0?ELITE:phase==1?PLUS:PRO):p<mob+elite+plus?PLUS:PRO;
        Enemy e=new Enemy(ENEMY_W/2+random.nextFloat()*(WIDTH-ENEMY_W),-ENEMY_H/2,type,speedMultiplier,0);
        e.hp=(int)(new int[]{30,60,80,100,300}[type]*hpMultiplier);
        if(e.vx!=0 && random.nextBoolean()) e.vx=-e.vx; enemies.add(e);
    }
    private void shootHero() {
        if(powerMode==0) bullets.add(new Bullet(heroX,heroY-20,0,-250,30,true));
        else if(powerMode==SPREAD) for(int i=-1;i<=1;i++) bullets.add(new Bullet(heroX+i*20,heroY-20,i*75,-250,20,true));
        else for(int i=0;i<20;i++) { double a=Math.toRadians(180+i*9); bullets.add(new Bullet(heroX,heroY-20,(float)Math.cos(a)*200,(float)Math.sin(a)*200-200,15,true)); }
    }
    private void shootEnemy(Enemy e) {
        float y=e.y+ENEMY_H/2;
        if(e.type==ELITE) bullets.add(new Bullet(e.x,y,0,375,15,false));
        else if(e.type==PLUS) for(int i=-1;i<=1;i+=2) bullets.add(new Bullet(e.x+i*15,y,0,250,15,false));
        else if(e.type==PRO) for(int i=-1;i<=1;i++) bullets.add(new Bullet(e.x+i*20,y,i*75,250,12,false));
        else if(e.type==BOSS) for(int i=0;i<20;i++) { double a=Math.toRadians(i*18); bullets.add(new Bullet(e.x,y,(float)Math.cos(a)*200,(float)Math.sin(a)*200,15,false)); }
    }
    private void enemyDestroyed(Enemy e,boolean drop) {
        score+=e.points(); if(e.boss) { bossActive=false; bossChanged=true; explosionEvent=true; if(drop) for(int i=0;i<3;i++) supplies.add(new Supply(e.x,e.y+i*40,random.nextInt(5))); }
        else if(drop && e.elite && random.nextFloat()<0.7f) supplies.add(new Supply(e.x,e.y,random.nextInt(e.type==ELITE?3:e.type==PLUS?4:5)));
    }
    private void activate(int type) {
        supplyEvent=true;
        if(type==BLOOD) hp=Math.min(HERO_MAX_HP,hp+30);
        else if(type==SPREAD||type==CIRCLE) { powerMode=type; powerTimer=3; }
        else if(type==BOMB) {
            explosionEvent=true;
            for(Iterator<Enemy> it=enemies.iterator();it.hasNext();) { Enemy e=it.next(); if(e.boss) continue; e.hp-=e.type==PRO?100:9999; if(e.hp<=0) { enemyDestroyed(e,false); it.remove(); } }
            for(Iterator<Bullet> it=bullets.iterator();it.hasNext();) if(!it.next().friendly) it.remove();
        } else if(type==FREEZE) {
            for(Enemy e:enemies) { if(e.type==MOB) e.freeze=Float.MAX_VALUE; else if(e.type==ELITE) e.freeze=4; else if(e.type==PLUS) e.freeze=3; else if(e.type==PRO) e.slow=5; }
            for(Bullet b:bullets) if(!b.friendly) b.freeze=5;
        }
    }
    static boolean overlap(float ax,float ay,float aw,float ah,float bx,float by,float bw,float bh) { return Math.abs(ax-bx)<(aw+bw)/2 && Math.abs(ay-by)<(ah+bh)/2; }
}
