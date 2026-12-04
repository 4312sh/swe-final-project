package kr.jrpg.type;

/**
 * 속성 5종 (오행). 유닛은 방어 속성 1개, 스킬은 공격 속성 1개를 가진다.
 *
 * 상극 순환: 목 → 토 → 수 → 화 → 금 → 목
 * 방어 속성이 순환에서 몇 칸 떨어져 있는지(offset)로 배율이 정해진다.
 */
public enum Element {
    WOOD("목"), EARTH("토"), WATER("수"), FIRE("화"), METAL("금");

    /** offset 0~4 에 대응하는 배율. 모든 속성이 2.0 / 1.5 / 1.0 / 0.75 / 0.5 를 한 번씩 가진다. */
    private static final double[] BY_OFFSET = {1.0, 2.0, 1.5, 0.75, 0.5};

    private final String label;

    Element(String label) {
        this.label = label;
    }

    /** 이 속성으로 def 속성을 공격할 때의 배율 */
    public double against(Element def) {
        int offset = (def.ordinal() - this.ordinal() + 5) % 5;
        return BY_OFFSET[offset];
    }

    public String getLabel() {
        return label;
    }

    /** 배율을 화면용 문구로 바꾼다. 예) 2.0 → "효과 좋음 ×2.0" */
    public static String describe(double multiplier) {
        String mark = "×" + (multiplier == 0.75 ? "0.75" : String.format("%.1f", multiplier));
        if (multiplier > 1.0) return "효과 좋음 " + mark;
        if (multiplier < 1.0) return "효과 별로 " + mark;
        return "보통 " + mark;
    }
}
