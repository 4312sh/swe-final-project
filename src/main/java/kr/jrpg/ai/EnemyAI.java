package kr.jrpg.ai;

import kr.jrpg.game.Battle;
import kr.jrpg.skill.Skill;
import kr.jrpg.unit.Enemy;
import kr.jrpg.unit.Unit;

import java.util.ArrayList;
import java.util.List;
import java.util.Random;

/**
 * 적 행동 결정.
 *  - MP 가 있으면 60% 확률로 고유 스킬, 아니면 기본 공격
 *  - 60% 확률로 상성이 가장 좋은 영웅을, 나머지는 무작위 영웅을 노린다
 */
public class EnemyAI {
    /** AI 가 고른 행동: 스킬과 대상 */
    public record Decision(Skill skill, Unit target) {}

    private final Random random;

    public EnemyAI(Random random) {
        this.random = random;
    }

    public Decision decide(Enemy enemy, Battle battle) {
        Skill skill = enemy.getBasicAttack();
        List<Skill> usable = new ArrayList<>();
        for (Skill s : enemy.getSkills()) if (enemy.canPay(s.getMpCost())) usable.add(s);
        if (!usable.isEmpty() && random.nextDouble() < 0.6) {
            skill = usable.get(random.nextInt(usable.size()));
        }

        List<Unit> targets = battle.opponentsOf(enemy);
        Unit target = null;
        if (!targets.isEmpty()) {
            target = targets.get(random.nextInt(targets.size()));
            if (skill.getElement() != null && random.nextDouble() < 0.6) {
                for (Unit t : targets) {
                    if (skill.getElement().against(t.getDefElement()) > skill.getElement().against(target.getDefElement())) {
                        target = t;
                    }
                }
            }
        }
        return new Decision(skill, target);
    }
}
