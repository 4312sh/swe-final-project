package kr.jrpg.item;

import kr.jrpg.unit.Hero;
import kr.jrpg.unit.Party;

/** 부활: 기절한 동료 1명을 HP 50% 로 복귀 */
public class ReviveItem implements Item {
    @Override
    public String getName() {
        return "불사조 깃털";
    }

    @Override
    public ItemCategory getCategory() {
        return ItemCategory.REVIVE;
    }

    @Override
    public String getDescription(Party party) {
        return "기절한 동료 1명을 HP 50% 로 부활시킵니다";
    }

    @Override
    public boolean isAvailable(Party party) {
        return party.hasFainted();
    }

    @Override
    public boolean needsTarget() {
        return true;
    }

    @Override
    public boolean canTarget(Hero hero) {
        return hero.isFainted();
    }

    @Override
    public void apply(Party party, Hero target) {
        target.revive(0.5);
    }
}
