package kr.jrpg.item;

import kr.jrpg.type.StatType;
import kr.jrpg.unit.Hero;
import kr.jrpg.unit.Party;

/** 강화: 고른 동료 1명의 스탯 1종 상승 */
public class UpgradeItem implements Item {
    private final String name;
    private final StatType stat;
    private final int amount;

    public UpgradeItem(String name, StatType stat, int amount) {
        this.name = name;
        this.stat = stat;
        this.amount = amount;
    }

    @Override
    public String getName() {
        return name;
    }

    @Override
    public ItemCategory getCategory() {
        return ItemCategory.UPGRADE;
    }

    @Override
    public String getDescription(Party party) {
        return "동료 1명의 " + stat.getLabel() + " +" + amount + ". 아래에서 대상을 고르세요";
    }

    @Override
    public boolean isAvailable(Party party) {
        return true;
    }

    @Override
    public boolean needsTarget() {
        return true;
    }

    /** 기절한 동료는 강화할 수 없다 */
    @Override
    public boolean canTarget(Hero hero) {
        return !hero.isFainted();
    }

    @Override
    public void apply(Party party, Hero target) {
        target.upgrade(stat, amount);
    }

    public StatType getStat() { return stat; }
    public int getAmount() { return amount; }
}
