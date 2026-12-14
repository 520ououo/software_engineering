/*
 * GameStateTest：本地游戏逻辑测试
 * ├─ bulletDestroysEnemyOnceAndScores()：击毁、计分与清理
 * ├─ eliteNeedsTwoHitsAndCollisionDoesNotDependOnBullets()：精英机血量与飞机碰撞
 * └─ clampsHeroAndRemovesOffscreenObjects()：移动边界和出界清理
 */
package com.example.aircraftwar2026;

import static org.junit.Assert.*;
import java.util.Random;
import org.junit.Test;

public class GameStateTest {
    @Test public void bulletDestroysEnemyOnceAndScores() {
        GameState game = new GameState(new Random(1));
        game.enemies.add(new GameState.Enemy(100, 200, false));
        game.bullets.add(new GameState.Bullet(100, 200, true));
        game.update(0);
        assertEquals(10, game.score);
        assertTrue(game.enemies.isEmpty());
        assertTrue(game.bullets.isEmpty());
    }

    @Test public void eliteNeedsTwoHitsAndCollisionDoesNotDependOnBullets() {
        GameState game = new GameState(new Random(1));
        game.enemies.add(new GameState.Enemy(100, 200, true));
        game.bullets.add(new GameState.Bullet(100, 200, true));
        game.update(0);
        assertEquals(30, game.enemies.get(0).hp);
        game.bullets.add(new GameState.Bullet(100, 200, true));
        game.update(0);
        assertEquals(15, game.score);
        game.enemies.add(new GameState.Enemy(game.heroX, game.heroY, false));
        game.update(0);
        assertEquals(50, game.hp);
    }

    @Test public void clampsHeroAndRemovesOffscreenObjects() {
        GameState game = new GameState(new Random(1));
        game.moveHero(-50, 900);
        assertEquals(GameState.HERO_W / 2, game.heroX, 0);
        assertEquals(GameState.HEIGHT - GameState.HERO_H / 2, game.heroY, 0);
        game.enemies.add(new GameState.Enemy(100, GameState.HEIGHT + GameState.ENEMY_H, false));
        game.bullets.add(new GameState.Bullet(100, -100, true));
        game.update(0);
        assertTrue(game.enemies.isEmpty());
        assertTrue(game.bullets.isEmpty());
    }
}
