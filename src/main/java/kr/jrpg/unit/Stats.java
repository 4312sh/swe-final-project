package kr.jrpg.unit;

import kr.jrpg.type.StatType;

import java.util.EnumMap;
import java.util.Map;

/**
 * 스테이터스 7종 묶음 (maxHp, maxMp, atk, matk, def, mdef, speed).
 * 값은 항상 범위를 지키도록 add() 로만 바꾼다.
 */
public class Stats {
    private final Map<StatType, Integer> values = new EnumMap<>(StatType.class);

    public Stats(int maxHp, int maxMp, int atk, int matk, int def, int mdef, int speed) {
        values.put(StatType.HP, maxHp);
        values.put(StatType.MP, maxMp);
        values.put(StatType.ATK, atk);
        values.put(StatType.MATK, matk);
        values.put(StatType.DEF, def);
        values.put(StatType.MDEF, mdef);
        values.put(StatType.SPEED, speed);
    }

    public int get(StatType type) {
        return values.get(type);
    }

    /** 스탯을 amount 만큼 올린다. MP 는 0, 나머지는 1 아래로 내려가지 않는다. */
    public void add(StatType type, int amount) {
        int min = (type == StatType.MP) ? 0 : 1;
        values.put(type, Math.max(min, get(type) + amount));
    }

    /** 모든 스탯에 배율을 곱한 새 Stats (적 스테이지 보정용) */
    public Stats scaled(double factor) {
        return new Stats(
                (int) Math.round(get(StatType.HP) * factor),
                (int) Math.round(get(StatType.MP) * factor),
                (int) Math.round(get(StatType.ATK) * factor),
                (int) Math.round(get(StatType.MATK) * factor),
                (int) Math.round(get(StatType.DEF) * factor),
                (int) Math.round(get(StatType.MDEF) * factor),
                (int) Math.round(get(StatType.SPEED) * factor));
    }

    public Stats copy() {
        return scaled(1.0);
    }

    public int getMaxHp() { return get(StatType.HP); }
    public int getMaxMp() { return get(StatType.MP); }
    public int getAtk() { return get(StatType.ATK); }
    public int getMatk() { return get(StatType.MATK); }
    public int getDef() { return get(StatType.DEF); }
    public int getMdef() { return get(StatType.MDEF); }
    public int getSpeed() { return get(StatType.SPEED); }
}
