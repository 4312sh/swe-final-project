package kr.jrpg.item;

import kr.jrpg.unit.Hero;
import kr.jrpg.unit.HeroClass;
import kr.jrpg.unit.Party;

/** 영입: 새 동료 1명을 대기 멤버로 추가 */
public class RecruitItem implements Item {
    private final HeroClass heroClass;
    private final int skin;

    public RecruitItem(HeroClass heroClass, int skin) {
        this.heroClass = heroClass;
        this.skin = skin;
    }

    @Override
    public String getName() {
        return heroClass.getLabel() + " 합류";
    }

    @Override
    public ItemCategory getCategory() {
        return ItemCategory.RECRUIT;
    }

    @Override
    public String getDescription(Party party) {
        return heroClass.getSkinName(skin) + " · " + heroClass.getRole() + " · " + heroClass.getElement().getLabel()
                + " 속성. 대기 슬롯에 추가됩니다 (" + party.size() + " → " + (party.size() + 1) + "명)";
    }

    @Override
    public boolean isAvailable(Party party) {
        return party.hasRoom();
    }

    @Override
    public void apply(Party party, Hero target) {
        party.add(new Hero(heroClass, skin));
    }

    public HeroClass getHeroClass() { return heroClass; }
    public int getSkin() { return skin; }
}
