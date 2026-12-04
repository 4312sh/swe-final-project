package kr.jrpg.item;

import kr.jrpg.unit.Hero;
import kr.jrpg.unit.Party;

/** 회복: 쓰러지지 않은 파티 전원 HP 30% 회복 */
public class HealItem implements Item {
    @Override
    public String getName() {
        return "숲의 약초";
    }

    @Override
    public ItemCategory getCategory() {
        return ItemCategory.HEAL;
    }

    @Override
    public String getDescription(Party party) {
        return "쓰러지지 않은 동료 전원의 HP 를 최대치의 30% 만큼 회복합니다";
    }

    @Override
    public boolean isAvailable(Party party) {
        for (Hero h : party.getMembers()) if (!h.isFainted() && h.getHp() < h.getMaxHp()) return true;
        return false;
    }

    @Override
    public void apply(Party party, Hero target) {
        for (Hero h : party.getMembers()) h.heal((int) Math.round(h.getMaxHp() * 0.3));
    }
}
