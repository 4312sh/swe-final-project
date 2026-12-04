package kr.jrpg.unit;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

/**
 * 플레이어 파티 (최대 6명).
 * 리스트의 앞 2칸이 출전, 나머지는 대기(벤치).
 */
public class Party {
    public static final int MAX_SIZE = 6;
    public static final int ACTIVE_SLOTS = 2;

    private final List<Hero> members = new ArrayList<>();

    public boolean hasRoom() {
        return members.size() < MAX_SIZE;
    }

    public boolean add(Hero hero) {
        if (!hasRoom()) return false;
        members.add(hero);
        return true;
    }

    public List<Hero> getMembers() {
        return Collections.unmodifiableList(members);
    }

    public int size() {
        return members.size();
    }

    /** 출전 칸의 영웅 (기절했어도 교체 전까지는 자리에 있다). 칸이 비면 null */
    public Hero getActive(int slot) {
        return slot < members.size() && slot < ACTIVE_SLOTS ? members.get(slot) : null;
    }

    /** 출전 중인 영웅들 (기절 포함) */
    public List<Hero> getActive() {
        return new ArrayList<>(members.subList(0, Math.min(ACTIVE_SLOTS, members.size())));
    }

    /** 출전 중이면서 쓰러지지 않은 영웅들 */
    public List<Hero> getActiveAlive() {
        List<Hero> list = new ArrayList<>();
        for (Hero h : getActive()) if (!h.isFainted()) list.add(h);
        return list;
    }

    /** 대기 멤버 (기절 포함) */
    public List<Hero> getBench() {
        if (members.size() <= ACTIVE_SLOTS) return new ArrayList<>();
        return new ArrayList<>(members.subList(ACTIVE_SLOTS, members.size()));
    }

    public List<Hero> getBenchAlive() {
        List<Hero> list = new ArrayList<>();
        for (Hero h : getBench()) if (!h.isFainted()) list.add(h);
        return list;
    }

    public boolean isActive(Hero hero) {
        int i = members.indexOf(hero);
        return i >= 0 && i < ACTIVE_SLOTS;
    }

    public int slotOf(Hero hero) {
        return members.indexOf(hero);
    }

    /** 출전 칸 중 기절해서 교체가 필요한 칸 번호들 (대기 생존자가 있을 때만) */
    public List<Integer> slotsNeedingSwap() {
        List<Integer> slots = new ArrayList<>();
        int benchAlive = getBenchAlive().size();
        for (int slot = 0; slot < Math.min(ACTIVE_SLOTS, members.size()) && benchAlive > 0; slot++) {
            if (members.get(slot).isFainted()) {
                slots.add(slot);
                benchAlive--;
            }
        }
        return slots;
    }

    /** 출전 칸 slot 의 영웅과 대기 영웅 benchHero 의 자리를 바꾼다 */
    public void swapIn(int slot, Hero benchHero) {
        int from = members.indexOf(benchHero);
        if (slot < 0 || slot >= ACTIVE_SLOTS || from < ACTIVE_SLOTS) {
            throw new IllegalArgumentException("교체할 수 없는 자리입니다");
        }
        Collections.swap(members, slot, from);
    }

    public boolean isAllFainted() {
        for (Hero h : members) if (!h.isFainted()) return false;
        return true;
    }

    public boolean hasFainted() {
        for (Hero h : members) if (h.isFainted()) return true;
        return false;
    }
}
