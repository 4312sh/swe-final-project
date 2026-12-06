package kr.jrpg.skill;

import kr.jrpg.game.Battle;
import kr.jrpg.type.TargetType;
import kr.jrpg.unit.Hero;
import kr.jrpg.unit.Unit;

/**
 * 교체: 출전 중인 영웅(사용자)이 빠지고, 대기 중인 살아 있는 동료(대상)가 그 자리에 들어온다.
 *
 * 규칙
 *  - 교체를 고른 영웅은 이번 라운드의 행동을 소모한다 (교체 자체가 그 영웅의 행동)
 *  - 우선도 2 : 방어(1) 보다도 먼저, 라운드 맨 앞에서 처리된다
 *  - 들어온 동료는 이번 라운드에는 행동하지 못한다 (행동 목록이 라운드 시작 때 이미 정해졌기 때문)
 *  - 빠진 영웅을 노리던 공격/회복은 들어온 동료에게 간다 (Battle 이 처리)
 */
public class SwapSkill implements Skill {
    /** 방어(1) 보다 먼저 */
    public static final int PRIORITY = 2;

    @Override
    public void execute(Unit user, Unit target, Battle battle) {
        if (!(user instanceof Hero out) || !(target instanceof Hero in)) {
            throw new IllegalArgumentException("교체는 영웅끼리만 할 수 있습니다");
        }
        battle.swapHeroes(out, in);
    }

    @Override public String getName() { return "교체"; }
    @Override public int getMpCost() { return 0; }
    @Override public TargetType getTargetType() { return TargetType.BENCH_ALLY; }
    @Override public int getPriority() { return PRIORITY; }
    @Override public String getDescription() { return "대기 중인 동료와 자리를 바꾼다. 이번 라운드 행동을 쓰고, 들어온 동료는 다음 라운드부터 행동한다"; }
    @Override public String getSummary() { return "대기 동료와 교체 · 선행동"; }
}
