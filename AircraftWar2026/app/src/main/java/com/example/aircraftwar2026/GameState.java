package com.example.aircraftwar2026;

import java.util.ArrayList;
import java.util.Iterator;
import java.util.List;
import java.util.Random;

/** 与画布无关的游戏状态；坐标以原桌面游戏的 512×768 为基准。 */
class GameState {
    static final float WIDTH = 512, HEIGHT = 768;
    static final float HERO_W = 76, HERO_H = 62, ENEMY_W = 64, ENEMY_H = 52;
    static final float BULLET_W = 12, BULLET_H = 25;
    static class Enemy {
        float x, y; int hp; final boolean elite, boss;
        Enemy(float x, float y, boolean elite) { this(x, y, elite, false); }
        Enemy(float x, float y, boolean elite, boolean boss) { this.x = x; this.y = y; this.elite = elite; this.boss = boss; hp = boss ? 300 : elite ? 60 : 30; }
    }
    static class Bullet {
        float x, y; final boolean friendly;
        Bullet(float x, float y, boolean friendly) { this.x = x; this.y = y; this.friendly = friendly; }
    }
    static class Supply {
        float x, y;
        Supply(float x, float y) { this.x = x; this.y = y; }
    }
    final List<Enemy> enemies = new ArrayList<>();
    final List<Bullet> bullets = new ArrayList<>();
    final List<Supply> supplies = new ArrayList<>();
    private final Random random;
    float heroX = WIDTH / 2, heroY = HEIGHT - 75;
    int hp = 100, score;
    boolean gameOver;
    private float spawnTimer, shootTimer, enemyShootTimer;
    final String difficulty;
    private int nextBossScore;
    boolean bossActive, hitEvent, supplyEvent, bossChanged, gameOverEvent;

    GameState(Random random) { this(random, "normal"); }
    GameState(Random random, String difficulty) {
        this.random = random;
        this.difficulty = "easy".equals(difficulty) || "hard".equals(difficulty) ? difficulty : "normal";
        nextBossScore = "easy".equals(this.difficulty) ? Integer.MAX_VALUE : "hard".equals(this.difficulty) ? 400 : 500;
    }
    void moveHero(float x, float y) {
        heroX = Math.max(HERO_W / 2, Math.min(WIDTH - HERO_W / 2, x));
        heroY = Math.max(HERO_H / 2, Math.min(HEIGHT - HERO_H / 2, y));
    }
    void update(float dt) {
        if (gameOver) return;
        spawnTimer += dt; shootTimer += dt; enemyShootTimer += dt;
        float spawnCycle = "easy".equals(difficulty) ? 1f : "hard".equals(difficulty) ? 0.6f : 0.8f;
        int maxEnemies = "easy".equals(difficulty) ? 3 : "hard".equals(difficulty) ? 7 : 5;
        if (!bossActive && score >= nextBossScore) {
            enemies.add(new Enemy(WIDTH / 2, -ENEMY_H / 2, true, true));
            bossActive = true; bossChanged = true; nextBossScore += 700;
        }
        if (spawnTimer >= spawnCycle) {
            spawnTimer -= spawnCycle;
            if (enemies.size() < maxEnemies) enemies.add(new Enemy(ENEMY_W / 2 + random.nextFloat() * (WIDTH - ENEMY_W), -ENEMY_H / 2, random.nextFloat() >= ("easy".equals(difficulty) ? 0.9f : "hard".equals(difficulty) ? 0.5f : 0.7f)));
        }
        float shootCycle = "easy".equals(difficulty) ? 0.6f : "hard".equals(difficulty) ? 1f : 0.8f;
        float enemyCycle = "easy".equals(difficulty) ? 1.2f : "hard".equals(difficulty) ? 0.8f : 1f;
        if (shootTimer >= shootCycle) { shootTimer -= shootCycle; bullets.add(new Bullet(heroX, heroY - HERO_H / 2, true)); }
        if (enemyShootTimer >= enemyCycle) {
            enemyShootTimer -= enemyCycle;
            for (Enemy enemy : enemies) if (enemy.elite) bullets.add(new Bullet(enemy.x, enemy.y + ENEMY_H / 2, false));
        }
        for (Enemy enemy : enemies) if (!enemy.boss || enemy.y < 120) enemy.y += (enemy.boss ? 50 : enemy.elite ? 125 : 175) * dt;
        for (Bullet bullet : bullets) bullet.y += (bullet.friendly ? -400 : 300) * dt;
        for (Iterator<Bullet> it = bullets.iterator(); it.hasNext();) {
            Bullet bullet = it.next();
            if (bullet.y < -BULLET_H || bullet.y > HEIGHT + BULLET_H) { it.remove(); continue; }
            if (bullet.friendly) {
                for (Iterator<Enemy> enemyIt = enemies.iterator(); enemyIt.hasNext();) {
                    Enemy enemy = enemyIt.next();
                    if (overlap(bullet.x, bullet.y, BULLET_W, BULLET_H, enemy.x, enemy.y, ENEMY_W, ENEMY_H / 2)) {
                        enemy.hp -= 30; hitEvent = true;
                        if (enemy.hp <= 0) {
                            score += enemy.boss ? 100 : enemy.elite ? 15 : 10;
                            if ((enemy.elite || enemy.boss) && random.nextFloat() < 0.7f) supplies.add(new Supply(enemy.x, enemy.y));
                            if (enemy.boss) { bossActive = false; bossChanged = true; }
                            enemyIt.remove();
                        }
                        it.remove();
                        break;
                    }
                }
            } else if (overlap(bullet.x, bullet.y, BULLET_W, BULLET_H, heroX, heroY, HERO_W, HERO_H / 2)) {
                hp -= 15; hitEvent = true; it.remove();
            }
        }
        for (Iterator<Enemy> it = enemies.iterator(); it.hasNext();) {
            Enemy enemy = it.next();
            if (enemy.y - ENEMY_H / 2 > HEIGHT) { it.remove(); continue; }
            if (overlap(heroX, heroY, HERO_W, HERO_H / 2, enemy.x, enemy.y, ENEMY_W, ENEMY_H / 2)) { hp -= 50; if (enemy.boss) { bossActive = false; bossChanged = true; } it.remove(); }
        }
        for (Iterator<Supply> it = supplies.iterator(); it.hasNext();) {
            Supply item = it.next(); item.y += 100 * dt;
            if (item.y > HEIGHT + 24) it.remove();
            else if (overlap(heroX, heroY, HERO_W, HERO_H / 2, item.x, item.y, 32, 32)) {
                hp = Math.min(100, hp + 20); supplyEvent = true; it.remove();
            }
        }
        if (hp <= 0) { hp = 0; gameOver = true; gameOverEvent = true; }
    }
    static boolean overlap(float ax, float ay, float aw, float ah, float bx, float by, float bw, float bh) {
        return Math.abs(ax - bx) < (aw + bw) / 2 && Math.abs(ay - by) < (ah + bh) / 2;
    }
}
