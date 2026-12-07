package kr.jrpg.type;

/** 스테이터스 항목 7종 */
public enum StatType {
    HP("HP"), MP("MP"), ATK("물공"), MATK("마공"), DEF("물방"), MDEF("마방"), SPEED("속도");

    private final String label;

    StatType(String label) {
        this.label = label;
    }

    public String getLabel() {
        return label;
    }
}
