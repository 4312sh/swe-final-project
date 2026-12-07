package kr.jrpg.skill;

import kr.jrpg.game.Battle;
import kr.jrpg.game.BattleEvent;
import kr.jrpg.game.DamageCalculator;
import kr.jrpg.type.DamageType;
import kr.jrpg.type.Element;
import kr.jrpg.type.TargetType;
import kr.jrpg.unit.Unit;

/** 상대 1명에게 데미지를 주는 스킬 */
public class AttackSkill implements Skill {
    private final String name;
    private final DamageType damageType;
    private final Element element;
    private final int power;
    private final int mpCost;
    /** 방어력 무시 비율 (0.3 = 30% 무시) */
    private final double pierce;
    private final String description;

    public AttackSkill(String name, DamageType damageType, Element element, int power, int mpCost,
                       double pierce, String description) {
        this.name = name;
        this.damageType = damageType;
        this.element = element;
        this.power = power;
        this.mpCost = mpCost;
        this.pierce = pierce;
        this.description = description;
    }

    /** 기본 공격: 물리, 위력 10, MP 0, 사용자의 방어 속성과 같은 속성 */
    public static AttackSkill basic(Element userElement) {
        return new AttackSkill("기본 공격", DamageType.PHYSICAL, userElement, 10, 0, 0.0, "무기로 적 1명을 공격");
    }

    @Override
    public void execute(Unit user, Unit target, Battle battle) {
        DamageCalculator.Result r = DamageCalculator.calculate(user, target, this, battle.getRandom());
        target.takeDamage(r.amount());
        battle.emit(new BattleEvent.Damage(user, target, r.amount(), r.multiplier(), target.getGuardRate() < 1.0));
        if (target.isFainted()) battle.emit(new BattleEvent.Faint(target));
    }

    @Override public String getName() { return name; }
    @Override public int getMpCost() { return mpCost; }
    @Override public TargetType getTargetType() { return TargetType.ENEMY; }
    @Override public Element getElement() { return element; }
    @Override public String getDescription() { return description; }

    @Override
    public String getSummary() {
        return element.getLabel() + " · 위력 " + power + (mpCost > 0 ? " · MP " + mpCost : "");
    }

    public DamageType getDamageType() { return damageType; }
    public int getPower() { return power; }
    public double getPierce() { return pierce; }
}
