package kr.jrpg.skill;

import kr.jrpg.game.Battle;
import kr.jrpg.game.BattleEvent;
import kr.jrpg.type.TargetType;
import kr.jrpg.unit.Unit;

import java.util.List;

/** 방어: 이번 라운드 받는 데미지를 줄인다. 우선도 1 이라 라운드 맨 앞에 처리된다. */
public class GuardSkill implements Skill {
    private final String name;
    private final int mpCost;
    private final double rate;
    private final boolean wholeParty;
    private final String description;

    public GuardSkill(String name, int mpCost, double rate, boolean wholeParty, String description) {
        this.name = name;
        this.mpCost = mpCost;
        this.rate = rate;
        this.wholeParty = wholeParty;
        this.description = description;
    }

    /** 기본 '방어' 행동의 받는 피해 배율. 0.0 = 이번 라운드 피해를 전혀 받지 않음 (밸런스 조정은 이 값만 바꾸면 된다) */
    public static final double BASIC_GUARD_RATE = 0.0;

    /** 공통 '방어' 행동: 자신만, 이번 라운드 피해를 받지 않는다 */
    public static GuardSkill basic() {
        return new GuardSkill("방어", 0, BASIC_GUARD_RATE, false, "이번 라운드 받는 피해를 완전히 막는다");
    }

    @Override
    public void execute(Unit user, Unit target, Battle battle) {
        List<Unit> targets = wholeParty ? battle.alliesOf(user) : List.of(user);
        for (Unit u : targets) {
            u.setGuard(rate);
            battle.emit(new BattleEvent.Guard(user, u));
        }
    }

    @Override public String getName() { return name; }
    @Override public int getMpCost() { return mpCost; }
    @Override public TargetType getTargetType() { return wholeParty ? TargetType.ALL_ALLIES : TargetType.SELF; }
    @Override public String getDescription() { return description; }
    @Override public int getPriority() { return 1; }

    @Override
    public String getSummary() {
        return (wholeParty ? "아군 전체" : "자신") + " 방어" + (mpCost > 0 ? " · MP " + mpCost : "");
    }
}
