package kr.jrpg.util;

/** 한국어 조사 붙이기 (받침 유무에 따라 이/가, 은/는, 을/를) */
public final class Josa {
    private Josa() {}

    private static boolean hasBatchim(String word) {
        if (word == null || word.isEmpty()) return false;
        char last = word.charAt(word.length() - 1);
        if (last < 0xAC00 || last > 0xD7A3) return false;
        return (last - 0xAC00) % 28 != 0;
    }

    public static String iGa(String word) { return word + (hasBatchim(word) ? "이" : "가"); }
    public static String eunNeun(String word) { return word + (hasBatchim(word) ? "은" : "는"); }
    public static String eulReul(String word) { return word + (hasBatchim(word) ? "을" : "를"); }
}
