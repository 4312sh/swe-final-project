package kr.jrpg.game;

import kr.jrpg.unit.Enemy;
import kr.jrpg.unit.EnemyType;

import java.util.ArrayList;
import java.util.List;
import java.util.Random;

/** 스테이지별 적 2명 구성. 5스테이지마다 보스 + 졸개 1명 */
public final class EnemyFactory {
    private EnemyFactory() {}

    public static List<Enemy> forStage(int stage, Random random) {
        List<EnemyType> normals = new ArrayList<>();
        for (EnemyType t : EnemyType.values()) {
            if (!t.isBoss() && t.getFirstStage() <= stage) normals.add(t);
        }

        List<Enemy> enemies = new ArrayList<>();
        if (stage % 5 == 0) {
            enemies.add(new Enemy(EnemyType.GOBLIN_CHIEF, stage));
        } else {
            enemies.add(new Enemy(normals.get(random.nextInt(normals.size())), stage));
        }
        enemies.add(new Enemy(normals.get(random.nextInt(normals.size())), stage));
        return enemies;
    }
}
