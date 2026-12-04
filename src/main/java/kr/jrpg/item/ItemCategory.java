package kr.jrpg.item;

/** 보상 카드 상단 태그 */
public enum ItemCategory {
    RECRUIT("영입"), UPGRADE("강화"), REVIVE("부활"), HEAL("회복");

    private final String label;

    ItemCategory(String label) {
        this.label = label;
    }

    public String getLabel() {
        return label;
    }
}
