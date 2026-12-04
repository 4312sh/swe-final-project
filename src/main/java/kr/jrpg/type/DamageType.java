package kr.jrpg.type;

/** 데미지 타입. 물리는 물공/물방, 마법은 마공/마방을 사용한다. */
public enum DamageType {
    PHYSICAL("물리"), MAGIC("마법");

    private final String label;

    DamageType(String label) {
        this.label = label;
    }

    public String getLabel() {
        return label;
    }
}
