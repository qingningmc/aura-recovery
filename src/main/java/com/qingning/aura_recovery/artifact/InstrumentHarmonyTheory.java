package com.qingning.aura_recovery.artifact;

/**
 * 器修仙音专业声学音程判定引擎（客户端 HUD 与服务端 {@link ArtisanManager} 共用同套乐理规则）：
 * <ul>
 *   <li>根据相邻两音的半音音程差 {@code Δ = |s₂ - s₁|}（及十二平均律音级差 {@code Δ mod 12}）判定协和度；</li>
 *   <li>连续弹奏<b>协和音程</b>（宫徵纯五/纯四、清浊八度、三六和雅、流云级进）积攒<b>【谐律】</b>（清心、回气、净厄、护盾增益）；</li>
 *   <li>连续弹奏<b>不协和/激越音程</b>（变徵三全音、半音相激、大七寒芒、跨八度惊弦急跳）积攒<b>【裂律】</b>（破阵音波真伤、碎弹幕、范围震慑增益）；</li>
 *   <li>连续同向推进可叠起声学连击加成，满 100 即刻激发【太和清音】/【铮然破阵】/【宫移羽换·刚柔并济】，亦可收手潜行右键倾泻双值增幅主动音杀神通！</li>
 * </ul>
 */
public final class InstrumentHarmonyTheory {

    public static final int RESONANCE_NONE = 0;
    /** 纯正协和满盈：太和清音（回气疗伤 + 净除负面 + 护体清风） */
    public static final int RESONANCE_HARMONY = 1;
    /** 激越裂律满盈：变徵破阵（范围声波斩击 + 碎弹幕 + 震慑破隐） */
    public static final int RESONANCE_DISSONANCE = 2;
    /** 谐裂交融共满：宫移羽换·刚柔并济（护友回气与破阵杀音同发） */
    public static final int RESONANCE_DUAL_MASTER = 3;

    /** 停奏超过 20 秒后，双维余韵自然归于平静。 */
    public static final long EXPIRE_MS = 20_000L;

    private InstrumentHarmonyTheory() {
    }

    public static final class GaugeState {
        public int harmony = 0;
        public int dissonance = 0;
        public int consonantStreak = 0;
        public int dissonantStreak = 0;
        public int lastSemitone = Integer.MIN_VALUE;
        public long lastNoteMs = 0L;

        public void decayIfIdle(long nowMs) {
            if (this.lastNoteMs > 0L && nowMs - this.lastNoteMs > EXPIRE_MS) {
                this.harmony = 0;
                this.dissonance = 0;
                this.consonantStreak = 0;
                this.dissonantStreak = 0;
                this.lastSemitone = Integer.MIN_VALUE;
            }
        }

        public void clearGaugesKeepPitch() {
            this.harmony = 0;
            this.dissonance = 0;
            this.consonantStreak = 0;
            this.dissonantStreak = 0;
        }
    }

    public record StepResult(
            int harmonyGain,
            int dissonanceGain,
            int harmonyAfter,
            int dissonanceAfter,
            String intervalKey,
            boolean consonant,
            int triggeredResonance
    ) {
    }

    /**
     * 评估当前弹下的半音与上一音构成的音程，推进【谐律 / 裂律】双槽并返回判定结果。
     */
    public static StepResult evaluateAndAdvance(GaugeState state, int semitone, long nowMs) {
        state.decayIfIdle(nowMs);

        // 首音或停顿超过 6 秒后的重新起调：立宫定调
        if (state.lastSemitone == Integer.MIN_VALUE || nowMs - state.lastNoteMs > 6_000L) {
            state.lastSemitone = semitone;
            state.lastNoteMs = nowMs;
            state.consonantStreak = 1;
            state.dissonantStreak = 0;
            int gain = 8;
            state.harmony = Math.min(100, state.harmony + gain);
            return finishCheck(state, gain, 0, "open", true);
        }

        long dt = Math.max(0L, nowMs - state.lastNoteMs);
        int delta = Math.abs(semitone - state.lastSemitone);

        // 防连点宏刷分：同音极高频连敲（<150ms）或非人手极限同帧包（<32ms）不计律动值，但绝不影响琴声照常响起！
        if (dt < 32L || (delta == 0 && dt < 150L)) {
            return new StepResult(0, 0, state.harmony, state.dissonance, "steady", true, RESONANCE_NONE);
        }

        state.lastSemitone = semitone;
        state.lastNoteMs = nowMs;

        int mod = delta % 12;
        int baseH = 0;
        int baseD = 0;
        String key;
        boolean isConsonant;

        if (mod == 6) {
            // 三全音（增四度 / 减五度）：古乐「变徵」裂帛杀伐之音！
            baseD = 24;
            key = "tritone";
            isConsonant = false;
        } else if (mod == 1) {
            // 小二度（半音相激）：极强锋芒张力
            baseD = 22;
            key = "semitone";
            isConsonant = false;
        } else if (mod == 11) {
            // 大七度：寒芒刺调
            baseD = 20;
            key = "major_seventh";
            isConsonant = false;
        } else if (delta >= 14 && mod != 0 && mod != 7 && mod != 5) {
            // 跨八度非纯音程大跳（五声音阶与全音阶皆可施展）：惊弦破阵
            baseD = 19;
            key = "wide_leap";
            isConsonant = false;
        } else if (mod == 10) {
            // 小七度促跳（如五声音阶商->高宫、角->高商）：激越促调
            baseD = 16;
            key = "minor_seventh";
            isConsonant = false;
        } else if (delta == 12 || delta == 24 || delta == 36) {
            // 纯八度 / 双八度：清浊同源
            baseH = 17;
            key = "octave";
            isConsonant = true;
        } else if (mod == 7 || mod == 5) {
            // 纯五度 / 纯四度：三分损益·宫徵相生
            baseH = 19;
            key = "fifth_fourth";
            isConsonant = true;
        } else if (mod == 3 || mod == 4 || mod == 8 || mod == 9) {
            // 大小三度 / 大小六度：三六和雅
            baseH = 15;
            key = "third_sixth";
            isConsonant = true;
        } else if (delta == 2) {
            // 大二度级进：流云顺阶
            baseH = 12;
            key = "stepwise";
            isConsonant = true;
        } else {
            // 从容叠指（delta == 0 且 dt >= 150ms）：吟猱余韵
            baseH = 8;
            key = "repeat_grace";
            isConsonant = true;
        }

        // 极快刮奏/轮指（32ms~80ms）按 0.65 倍温和折算，既鼓励流水轮指又避免瞬间秒满
        float paceScale = dt < 80L ? 0.65F : 1.0F;

        int hGain = 0;
        int dGain = 0;
        if (isConsonant) {
            state.consonantStreak = Math.min(6, state.consonantStreak + 1);
            state.dissonantStreak = 0;
            hGain = Math.max(4, Math.round((baseH + (state.consonantStreak - 1) * 3) * paceScale));
            state.harmony = Math.min(100, state.harmony + hGain);
        } else {
            state.dissonantStreak = Math.min(6, state.dissonantStreak + 1);
            state.consonantStreak = 0;
            dGain = Math.max(5, Math.round((baseD + (state.dissonantStreak - 1) * 4) * paceScale));
            state.dissonance = Math.min(100, state.dissonance + dGain);
        }

        return finishCheck(state, hGain, dGain, key, isConsonant);
    }

    private static StepResult finishCheck(GaugeState state, int hGain, int dGain, String key, boolean consonant) {
        int triggered = RESONANCE_NONE;
        if (state.harmony >= 42 && state.dissonance >= 42 && state.harmony + state.dissonance >= 100) {
            triggered = RESONANCE_DUAL_MASTER;
            state.clearGaugesKeepPitch();
        } else if (state.harmony >= 100) {
            triggered = RESONANCE_HARMONY;
            state.harmony = 0;
            state.dissonance = Math.max(0, state.dissonance - 15);
            state.consonantStreak = 0;
        } else if (state.dissonance >= 100) {
            triggered = RESONANCE_DISSONANCE;
            state.dissonance = 0;
            state.harmony = Math.max(0, state.harmony - 15);
            state.dissonantStreak = 0;
        }
        return new StepResult(hGain, dGain, state.harmony, state.dissonance, key, consonant, triggered);
    }
}
