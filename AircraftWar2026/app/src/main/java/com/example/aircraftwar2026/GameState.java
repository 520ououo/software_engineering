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
        float x, y; int hp; final boolean elite;
        Enemy(float x, float y, boolean elite) { this.x = x; this.y = y; this.elite = elite; hp = elite ? 60 : 30; }
    }
    static class Bullet {
        float x, y; final boolean friendly;
        Bullet(float x, float y, boolean friendly) { this.x = x; this.y = y; this.friendly = friendly; }
    }
    final List<Enemy> enemies = new ArrayList<>();
    final List<Bullet> bullets = new ArrayList<>();
    private final Random random;
    float heroX = WIDTH / 2, heroY = HEIGHT - 75;
    int hp = 100, score;
    boolean gameOver;
    private float spawnTimer, shootTimer, enemyShootTimer;

    GameState(Random random) { this.random = random; }
    void moveHero(float x, float y) {
        heroX = Math.max(HERO_W / 2, Math.min(WIDTH - HERO_W / 2, x));
        heroY = Math.max(HERO_H / 2, Math.min(HEIGHT - HERO_H / 2, y));
    }
    void update(float dt) {
        if (gameOver) return;
        spawnTimer += dt; shootTimer += dt; enemyShootTimer += dt;
        if (spawnTimer >= 0.8f) {
            spawnTimer -= 0.8f;
            if (enemies.size() < 5) enemies.add(new Enemy(ENEMY_W / 2 + random.nextFloat() * (WIDTH - ENEMY_W), -ENEMY_H / 2, random.nextFloat() >= 0.7f));
        }
        if (shootTimer >= 0.4f) { shootTimer -= 0.4f; bullets.add(new Bullet(heroX, heroY - HERO_H / 2, true)); }
        if (enemyShootTimer >= 1.0f) {
            enemyShootTimer -= 1.0f;
            for (Enemy enemy : enemies) if (enemy.elite) bullets.add(new Bullet(enemy.x, enemy.y + ENEMY_H / 2, false));
        }
        for (Enemy enemy : enemies) enemy.y += (enemy.elite ? 125 : 175) * dt;
        for (Bullet bullet : bullets) bullet.y += (bullet.friendly ? -400 : 300) * dt;
        for (Iterator<Bullet> it = bullets.iterator(); it.hasNext();) {
            Bullet bullet = it.next();
            if (bullet.y < -BULLET_H || bullet.y > HEIGHT + BULLET_H) { it.remove(); continue; }
            if (bullet.friendly) {
                for (Iterator<Enemy> enemyIt = enemies.iterator(); enemyIt.hasNext();) {
                    Enemy enemy = enemyIt.next();
                    if (overlap(bullet.x, bullet.y, BULLET_W, BULLET_H, enemy.x, enemy.y, ENEMY_W, ENEMY_H / 2)) {
                        enemy.hp -= 30;
                        if (enemy.hp <= 0) { score += enemy.elite ? 15 : 10; enemyIt.remove(); }
                        it.remove();
                        break;
                    }
                }
            } else if (overlap(bullet.x, bullet.y, BULLET_W, BULLET_H, heroX, heroY, HERO_W, HERO_H / 2)) {
                hp -= 15; it.remove();
            }
        }
        for (Iterator<Enemy> it = enemies.iterator(); it.hasNext();) {
            Enemy enemy = it.next();
            if (enemy.y - ENEMY_H / 2 > HEIGHT) { it.remove(); continue; }
            if (overlap(heroX, heroY, HERO_W, HERO_H / 2, enemy.x, enemy.y, ENEMY_W, ENEMY_H / 2)) { hp -= 50; it.remove(); }
        }
        if (hp <= 0) { hp = 0; gameOver = true; }
    }
    static boolean overlap(float ax, float ay, float aw, float ah, float bx, float by, float bw, float bh) {
        return Math.abs(ax - bx) < (aw + bw) / 2 && Math.abs(ay - by) < (ah + bh) / 2;
    }
}
