package kr.jrpg.item;

import kr.jrpg.unit.Hero;
import kr.jrpg.unit.Party;

/**
 * 승리 보상 아이템. 종류별 효과는 apply() 구현으로만 다르다 (if 분기 금지).
 */
public interface Item {
    String getName();

    ItemCategory getCategory();

    /** 보상 카드에 쓰는 설명 */
    String getDescription(Party party);

    /** 지금 파티 상태에서 후보로 나올 수 있는지 (예: 6명이면 영입 불가) */
    boolean isAvailable(Party party);

    /** 대상 영웅을 골라야 하는 아이템인지 */
    default boolean needsTarget() {
        return false;
    }

    /** hero 를 대상으로 고를 수 있는지 */
    default boolean canTarget(Hero hero) {
        return true;
    }

    /** 효과 적용. 대상이 필요 없는 아이템은 target 이 null */
    void apply(Party party, Hero target);
}
