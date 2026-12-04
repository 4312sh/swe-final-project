package kr.jrpg.skill;

import kr.jrpg.game.Battle;
import kr.jrpg.game.BattleEvent;
import kr.jrpg.type.TargetType;
import kr.jrpg.unit.Unit;

/** 아군 1명 회복. 회복량 = 위력 × 마공 / 10 */
public class HealSkill implements Skill {
    private final String name;
    private final int power;
    private final int mpCost;
    private final String description;

    public HealSkill(String name, int power, int mpCost, String description) {
        this.name = name;
        this.power = power;
        this.mpCost = mpCost;
        this.description = description;
    }

    public int amountFor(Unit user) {
        return (int) Math.round(power * user.getStats().getMatk() / 10.0);
    }

    @Override
    public void execute(Unit user, Unit target, Battle battle) {
        int healed = target.heal(amountFor(user));
        battle.emit(new BattleEvent.Heal(user, target, healed));
    }

    @Override public String getName() { return name; }
    @Override public int getMpCost() { return mpCost; }
    @Override public TargetType getTargetType() { return TargetType.ALLY; }
    @Override public String getDescription() { return description; }
    @Override public String getSummary() { return "회복 · 위력 " + power + " · MP " + mpCost; }
}
