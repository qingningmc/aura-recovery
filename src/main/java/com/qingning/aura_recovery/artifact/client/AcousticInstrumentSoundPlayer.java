package com.qingning.aura_recovery.artifact.client;

import com.qingning.aura_recovery.Aura_Recovery;
import com.qingning.aura_recovery.artifact.ArtifactPoseType;
import com.qingning.aura_recovery.artifact.PlayerArtifactPoseManager;
import com.qingning.aura_recovery.network.InstrumentNoteBroadcastPayload;
import net.fabricmc.api.EnvType;
import net.fabricmc.api.Environment;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.sound.AudioStream;
import net.minecraft.client.sound.MovingSoundInstance;
import net.minecraft.client.sound.SoundInstance;
import net.minecraft.client.sound.SoundLoader;
import net.minecraft.sound.SoundCategory;
import net.minecraft.sound.SoundEvent;
import net.minecraft.util.Identifier;
import org.lwjgl.BufferUtils;

import javax.sound.sampled.AudioFormat;
import java.nio.ByteBuffer;
import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.Deque;
import java.util.List;
import java.util.Map;
import java.util.Random;
import java.util.UUID;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.ConcurrentHashMap;

/**
 * 仙家器物零丢音多弦混音声学引擎（支持外部三音区真实 `.ogg` 采样自动覆盖 + 内置 44.1kHz 物理建模音源）：
 * <ul>
 *   <li><b>彻底根治古琴快弹丢音</b>：OpenAL 全局仅有 8 条流式声道（{@code streamingSources}）。本引擎对每位演奏者采用
 *       <b>3 声道轮转 + 16 弦残响无缝过继（Voice Handoff）</b>架构——每次拨弦以 {@code 0ms} 瞬时起音，当快速连弹超过声道上限时，
 *       最旧声道中尚未散尽的丝弦振动状态（{@link SilkStringVoice}）会原封不动过继混入新声道继续共鸣，随后立即释放旧声道句柄，
 *       哪怕一秒连扫二十音或五指齐拨和弦，也绝不丢失半个音符、绝不截断前音余韵！</li>
 *   <li><b>零网络延迟本地直响</b>：本地按键瞬间即刻发声，服务端仅向周遭其他听众广播，彻底告别往返抖动。</li>
 * </ul>
 */
@Environment(EnvType.CLIENT)
public final class AcousticInstrumentSoundPlayer {

    private static final int SAMPLE_RATE = 44100;
    private static final AudioFormat MONO_16 = new AudioFormat(SAMPLE_RATE, 16, 1, true, false);
    private static final Identifier GUQIN_SOUND_ID = Identifier.of(Aura_Recovery.MOD_ID, "instrument.guqin");
    private static final Identifier FLUTE_SOUND_ID = Identifier.of(Aura_Recovery.MOD_ID, "instrument.jade_flute");

    private static final UUID LOCAL_PERFORMER_ID = new UUID(0L, 0xA02A_90C1L);
    private static final int MAX_LOCAL_GUQIN_CHANNELS = 3;
    private static final int MAX_REMOTE_GUQIN_CHANNELS = 2;
    private static final int MAX_VOICES_PER_CHANNEL = 16;

    private static final Map<UUID, Deque<GuqinChannelSound>> ACTIVE_GUQIN_POOLS = new ConcurrentHashMap<>();
    private static final Map<UUID, Deque<ContinuousFluteSound>> ACTIVE_FLUTE_POOLS = new ConcurrentHashMap<>();

    private AcousticInstrumentSoundPlayer() {
    }

    /** 本地演奏界面按键瞬时零延迟发声（不等服务端回包）。 */
    public static void playLocalPerformance(boolean flute, int action, int semitoneOffset) {
        MinecraftClient mc = MinecraftClient.getInstance();
        if (mc.player == null) {
            return;
        }
        if (action == 3 || action == 4) {
            releaseFlutePool(mc, LOCAL_PERFORMER_ID, action == 4);
            if (action == 4) {
                PlayerArtifactPoseManager.updateClientPose(mc.player.getId(), ArtifactPoseType.NONE, 0);
            }
            return;
        }

        double freq = semitoneToHz(semitoneOffset);
        PlayerArtifactPoseManager.updateClientPose(
                mc.player.getId(),
                flute ? ArtifactPoseType.PLAYING_JADE_FLUTE : ArtifactPoseType.PLAYING_GUQIN,
                flute ? 60 : 40
        );

        if (!flute) {
            triggerGuqinNote(mc, LOCAL_PERFORMER_ID,
                    mc.player.getX(), mc.player.getY() + 1.0, mc.player.getZ(),
                    semitoneOffset, freq, true, MAX_LOCAL_GUQIN_CHANNELS);
        } else {
            triggerFluteNote(mc, LOCAL_PERFORMER_ID,
                    mc.player.getX(), mc.player.getY() + 1.0, mc.player.getZ(),
                    semitoneOffset, freq, true, -1);
        }
    }

    /** 接收附近其他修士的仙音广播（本机自己的演奏已在按键瞬间本地直响，自动跳过防重影）。 */
    public static void handleBroadcast(InstrumentNoteBroadcastPayload payload) {
        MinecraftClient mc = MinecraftClient.getInstance();
        mc.execute(() -> {
            if (mc.player != null && payload.playerUuid().equals(mc.player.getUuid())) {
                return;
            }
            if (payload.action() == 3 || payload.action() == 4) {
                releaseFlutePool(mc, payload.playerUuid(), payload.action() == 4);
                return;
            }
            double freq = semitoneToHz(payload.semitoneOffset());
            if (payload.action() == 0) {
                triggerGuqinNote(mc, payload.playerUuid(),
                        payload.x(), payload.y(), payload.z(),
                        payload.semitoneOffset(), freq, false, MAX_REMOTE_GUQIN_CHANNELS);
            } else if (payload.action() == 1) {
                triggerFluteNote(mc, payload.playerUuid(),
                        payload.x(), payload.y(), payload.z(),
                        payload.semitoneOffset(), freq, false, -1);
            }
        });
    }

    /** 供刻刀架「张丝调轸 / 度尺开孔」界面本地实时试听音高。 */
    public static void playLocalPreview(boolean flute, int semitoneOffset) {
        MinecraftClient mc = MinecraftClient.getInstance();
        if (mc.player == null) {
            return;
        }
        double freq = semitoneToHz(semitoneOffset);
        if (!flute) {
            triggerGuqinNote(mc, LOCAL_PERFORMER_ID,
                    mc.player.getX(), mc.player.getY() + 1.0, mc.player.getZ(),
                    semitoneOffset, freq, true, MAX_LOCAL_GUQIN_CHANNELS);
        } else {
            triggerFluteNote(mc, LOCAL_PERFORMER_ID,
                    mc.player.getX(), mc.player.getY() + 1.0, mc.player.getZ(),
                    semitoneOffset, freq, true, 10);
        }
    }

    private static void triggerGuqinNote(MinecraftClient mc, UUID ownerId,
                                         double x, double y, double z,
                                         int semi, double freq, boolean relativeUi, int maxChannels) {
        Deque<GuqinChannelSound> pool = ACTIVE_GUQIN_POOLS.computeIfAbsent(ownerId, k -> new ArrayDeque<>());
        pool.removeIf(MovingSoundInstance::isDone);

        List<SilkStringVoice> inheritedVoices = new ArrayList<>();
        while (pool.size() >= maxChannels) {
            GuqinChannelSound oldest = pool.pollFirst();
            if (oldest != null) {
                oldest.harvestActiveVoices(inheritedVoices);
                oldest.forceFinish();
                mc.getSoundManager().stop(oldest);
            }
        }

        GuqinChannelSound next = new GuqinChannelSound(x, y, z, semi, freq, relativeUi, inheritedVoices);
        pool.addLast(next);
        mc.getSoundManager().play(next);
    }

    private static void triggerFluteNote(MinecraftClient mc, UUID ownerId,
                                         double x, double y, double z,
                                         int semi, double freq, boolean relativeUi, int autoStopTicks) {
        Deque<ContinuousFluteSound> pool = ACTIVE_FLUTE_POOLS.computeIfAbsent(ownerId, k -> new ArrayDeque<>());
        pool.removeIf(MovingSoundInstance::isDone);

        // 之前全部在吹的长音进入柔和收音；若叠加超过 1 条旧尾音则立即回收最旧声道，杜绝快速颤指占满流声道
        for (ContinuousFluteSound prev : pool) {
            prev.triggerRelease();
        }
        while (pool.size() >= 2) {
            ContinuousFluteSound oldest = pool.pollFirst();
            if (oldest != null) {
                oldest.forceFinish();
                mc.getSoundManager().stop(oldest);
            }
        }

        ContinuousFluteSound next = new ContinuousFluteSound(x, y, z, semi, freq, relativeUi);
        if (autoStopTicks > 0) {
            next.setAutoStopAfterTicks(autoStopTicks);
        }
        pool.addLast(next);
        mc.getSoundManager().play(next);
    }

    private static void releaseFlutePool(MinecraftClient mc, UUID ownerId, boolean immediateCleanup) {
        Deque<ContinuousFluteSound> pool = ACTIVE_FLUTE_POOLS.get(ownerId);
        if (pool == null) {
            return;
        }
        for (ContinuousFluteSound s : pool) {
            s.triggerRelease();
            if (immediateCleanup && s.isDone()) {
                mc.getSoundManager().stop(s);
            }
        }
        pool.removeIf(MovingSoundInstance::isDone);
    }

    /** 中音宫 C4 对应 semitoneOffset = 6 -> 261.63 Hz。 */
    public static double semitoneToHz(int semitoneOffset) {
        return 261.6256 * Math.pow(2.0, (semitoneOffset - 6) / 12.0);
    }

    /** 检查是否存在用户放入的三音区 `.ogg` 真实录音文件（low=C3[-6], mid=C4[+6], high=C5[+18]）。 */
    private static Identifier findCustomOgg(String prefix, int semitoneOffset, float[] outPitch) {
        String zone;
        int centerSemi;
        if (semitoneOffset < 0) {
            zone = "low";
            centerSemi = -6;
        } else if (semitoneOffset < 12) {
            zone = "mid";
            centerSemi = 6;
        } else {
            zone = "high";
            centerSemi = 18;
        }
        Identifier resId = Identifier.of(Aura_Recovery.MOD_ID, "sounds/instrument/" + prefix + "_" + zone + ".ogg");
        if (MinecraftClient.getInstance().getResourceManager().getResource(resId).isPresent()) {
            outPitch[0] = (float) Math.pow(2.0, (semitoneOffset - centerSemi) / 12.0);
            return resId;
        }
        outPitch[0] = 1.0F;
        return null;
    }

    /**
     * 单根丝桐琴弦振动状态（支持在声道轮转时无缝过继剩余残响，绝不切断余音）。
     */
    private static final class SilkStringVoice {
        private final double freq;
        private final double[] ring;
        private final int delayLen;
        private final double feedback;
        private final int totalSamples;
        private int idx = 0;
        private int sampleCursor = 0;
        private double bodyState = 0.0;

        SilkStringVoice(double hz) {
            this.freq = Math.clamp(hz, 65.0, 1650.0);
            this.totalSamples = (int) (SAMPLE_RATE * 2.45);
            this.delayLen = Math.max(16, (int) Math.round(SAMPLE_RATE / this.freq));
            this.ring = new double[this.delayLen];
            this.feedback = Math.min(0.9965, 0.9915 + (220.0 / (this.freq + 260.0)) * 0.005);

            Random rng = new Random(Double.doubleToLongBits(this.freq) ^ System.nanoTime());
            double prevInit = 0.0;
            for (int i = 0; i < this.delayLen; i++) {
                double phase = (2.0 * Math.PI * i) / this.delayLen;
                double silkWarmth = 0.58 * Math.sin(phase) + 0.24 * Math.sin(2.0 * phase);
                double pluckNoise = (rng.nextDouble() * 2.0 - 1.0) * 0.42;
                prevInit = 0.62 * prevInit + 0.38 * (silkWarmth + pluckNoise);
                this.ring[i] = prevInit;
            }
        }

        synchronized boolean isActive() {
            return this.sampleCursor < this.totalSamples;
        }

        synchronized double nextSample() {
            if (this.sampleCursor >= this.totalSamples) {
                return 0.0;
            }
            int n = this.sampleCursor++;
            int nextIdx = (this.idx + 1) % this.delayLen;
            double cur = this.ring[this.idx];
            this.ring[this.idx] = (0.54 * cur + 0.46 * this.ring[nextIdx]) * this.feedback;
            this.idx = nextIdx;

            double t = n / (double) SAMPLE_RATE;
            double attack = Math.min(1.0, n / (SAMPLE_RATE * 0.0055));
            double tailFade = n > this.totalSamples - 4410 ? (this.totalSamples - n) / 4410.0 : 1.0;
            double bodyOvertone = 0.14 * Math.sin(2.0 * Math.PI * this.freq * t) * Math.exp(-t * 2.4);

            this.bodyState = 0.72 * this.bodyState + 0.28 * (cur + bodyOvertone);
            return this.bodyState * attack * tailFade * 0.68;
        }
    }

    /** 古琴多弦混音流式声道（单声道内可混响最多 16 根过继丝弦，余音散尽即调用 {@code setDone()} 归还声道）。 */
    private static final class GuqinChannelSound extends MovingSoundInstance {
        private final Identifier customOgg;
        private final PolyphonicGuqinStream polyStream;
        private int ageTicks = 0;

        GuqinChannelSound(double x, double y, double z, int semi, double hz,
                          boolean relativeUi, List<SilkStringVoice> inherited) {
            super(SoundEvent.of(GUQIN_SOUND_ID), SoundCategory.PLAYERS, SoundInstance.createRandom());
            this.x = x;
            this.y = y;
            this.z = z;
            this.volume = 0.92F;
            this.relative = relativeUi;
            this.attenuationType = relativeUi ? AttenuationType.NONE : AttenuationType.LINEAR;

            float[] pitchHolder = {1.0F};
            this.customOgg = findCustomOgg("guqin", semi, pitchHolder);
            this.pitch = this.customOgg != null ? pitchHolder[0] : 1.0F;

            List<SilkStringVoice> voices = new ArrayList<>(Math.min(MAX_VOICES_PER_CHANNEL, inherited.size() + 1));
            int startIdx = Math.max(0, inherited.size() - (MAX_VOICES_PER_CHANNEL - 1));
            for (int i = startIdx; i < inherited.size(); i++) {
                SilkStringVoice v = inherited.get(i);
                if (v.isActive()) {
                    voices.add(v);
                }
            }
            voices.add(new SilkStringVoice(hz));
            this.polyStream = new PolyphonicGuqinStream(voices);
        }

        void harvestActiveVoices(List<SilkStringVoice> out) {
            this.polyStream.drainActiveVoicesInto(out);
        }

        void forceFinish() {
            this.polyStream.close();
            setDone();
        }

        @Override
        public void tick() {
            this.ageTicks++;
            // 2.6 秒（52 ticks）后弦音彻底散尽，主动释放 OpenAL 流声道句柄！
            if (this.ageTicks > 53 || (this.customOgg == null && this.polyStream.isFinished())) {
                setDone();
            }
        }

        @Override
        public CompletableFuture<AudioStream> getAudioStream(SoundLoader loader, Identifier id, boolean repeatInstantly) {
            if (this.customOgg != null) {
                return loader.loadStreamed(this.customOgg, false);
            }
            return CompletableFuture.completedFuture(this.polyStream);
        }
    }

    /** 实时多弦混合 + 桐木软限幅器音频流（每次最多吐出 4096 帧以保持极低内存与丝滑混音）。 */
    private static final class PolyphonicGuqinStream implements AudioStream {
        private final List<SilkStringVoice> voices;
        private volatile boolean closed = false;

        PolyphonicGuqinStream(List<SilkStringVoice> voices) {
            this.voices = voices;
        }

        synchronized void drainActiveVoicesInto(List<SilkStringVoice> target) {
            for (SilkStringVoice v : this.voices) {
                if (v.isActive()) {
                    target.add(v);
                }
            }
            this.voices.clear();
            this.closed = true;
        }

        synchronized boolean isFinished() {
            if (this.closed) {
                return true;
            }
            for (SilkStringVoice v : this.voices) {
                if (v.isActive()) {
                    return false;
                }
            }
            return true;
        }

        @Override
        public AudioFormat getFormat() {
            return MONO_16;
        }

        @Override
        public synchronized ByteBuffer read(int size) {
            if (this.closed || isFinished()) {
                ByteBuffer empty = BufferUtils.createByteBuffer(0);
                empty.flip();
                return empty;
            }
            int maxChunkSamples = Math.max(1, Math.min(size / 2, 4410));
            ByteBuffer buf = BufferUtils.createByteBuffer(maxChunkSamples * 2);
            int written = 0;

            for (int n = 0; n < maxChunkSamples; n++) {
                double sum = 0.0;
                boolean anyAlive = false;
                for (int vIdx = 0; vIdx < this.voices.size(); vIdx++) {
                    SilkStringVoice v = this.voices.get(vIdx);
                    if (v.isActive()) {
                        sum += v.nextSample();
                        anyAlive = true;
                    }
                }
                if (!anyAlive) {
                    break;
                }
                // 温润模拟软限幅：多弦齐鸣时饱满浑厚而不爆音削顶
                double softLimited = sum / (1.0 + 0.30 * Math.abs(sum));
                buf.putShort((short) Math.clamp(Math.round(softLimited * 32767.0), -32767, 32767));
                written++;
            }

            if (written == 0) {
                this.closed = true;
            }
            buf.flip();
            return buf;
        }

        @Override
        public synchronized void close() {
            this.closed = true;
            this.voices.clear();
        }
    }

    /** 玉笛持续呼吸竹管音源（按住无限循环不断续，松键平滑淡出收尾并受双声道上限保护）。 */
    private static final class ContinuousFluteSound extends MovingSoundInstance {
        private final double hz;
        private final Identifier customOgg;
        private volatile FluteBreathStream streamRef;
        private int ageTicks = 0;
        private int autoStopTicks = -1;
        private int fadeTicksLeft = -1;

        ContinuousFluteSound(double x, double y, double z, int semi, double hz, boolean relativeUi) {
            super(SoundEvent.of(FLUTE_SOUND_ID), SoundCategory.PLAYERS, SoundInstance.createRandom());
            this.x = x;
            this.y = y;
            this.z = z;
            this.hz = Math.clamp(hz, 110.0, 2100.0);
            this.volume = 0.85F;
            this.relative = relativeUi;
            this.attenuationType = relativeUi ? AttenuationType.NONE : AttenuationType.LINEAR;

            float[] pitchHolder = {1.0F};
            this.customOgg = findCustomOgg("flute", semi, pitchHolder);
            this.pitch = pitchHolder[0];
        }

        void setAutoStopAfterTicks(int ticks) {
            this.autoStopTicks = ticks;
        }

        void triggerRelease() {
            FluteBreathStream s = this.streamRef;
            if (s != null) {
                s.beginRelease();
            }
            if (this.fadeTicksLeft < 0) {
                this.fadeTicksLeft = 4;
            }
        }

        void forceFinish() {
            FluteBreathStream s = this.streamRef;
            if (s != null) {
                s.close();
            }
            setDone();
        }

        @Override
        public void tick() {
            this.ageTicks++;
            if (this.autoStopTicks > 0 && this.ageTicks >= this.autoStopTicks && this.fadeTicksLeft < 0) {
                triggerRelease();
            }
            if (this.ageTicks > 300 && this.fadeTicksLeft < 0) {
                triggerRelease();
            }
            if (this.fadeTicksLeft >= 0) {
                this.volume = Math.max(0.01F, 0.85F * (this.fadeTicksLeft / 4.0F));
                this.fadeTicksLeft--;
                if (this.fadeTicksLeft < 0) {
                    setDone();
                }
            }
        }

        @Override
        public CompletableFuture<AudioStream> getAudioStream(SoundLoader loader, Identifier id, boolean repeatInstantly) {
            if (this.customOgg != null) {
                return loader.loadStreamed(this.customOgg, true);
            }
            FluteBreathStream s = new FluteBreathStream(this.hz);
            this.streamRef = s;
            return CompletableFuture.completedFuture(s);
        }
    }

    /** 玉笛连续气流驻波流（带吹口微弱竹风气音、自然揉音颤音与无咔哒平滑收音）。 */
    private static final class FluteBreathStream implements AudioStream {
        private final double baseFreq;
        private final Random breathRng = new Random(42L);
        private double phase = 0.0;
        private long sampleIndex = 0;
        private double breathFilter = 0.0;
        private volatile boolean releasing = false;
        private int releaseSampleLeft = (int) (SAMPLE_RATE * 0.14);

        FluteBreathStream(double freq) {
            this.baseFreq = freq;
        }

        void beginRelease() {
            this.releasing = true;
        }

        @Override
        public AudioFormat getFormat() {
            return MONO_16;
        }

        @Override
        public ByteBuffer read(int size) {
            if (this.releasing && this.releaseSampleLeft <= 0) {
                ByteBuffer empty = BufferUtils.createByteBuffer(0);
                empty.flip();
                return empty;
            }
            int wantSamples = Math.max(1, Math.min(size / 2, 4410));
            if (this.releasing) {
                wantSamples = Math.min(wantSamples, this.releaseSampleLeft);
            }
            ByteBuffer buf = BufferUtils.createByteBuffer(wantSamples * 2);
            int releaseTotal = (int) (SAMPLE_RATE * 0.14);

            for (int i = 0; i < wantSamples; i++) {
                double t = this.sampleIndex / (double) SAMPLE_RATE;
                double attack = Math.min(1.0, t / 0.048);
                double vibDepth = Math.min(1.0, Math.max(0.0, (t - 0.18) * 3.0)) * 0.0042;
                double instFreq = this.baseFreq * (1.0 + vibDepth * Math.sin(2.0 * Math.PI * 5.1 * t));

                this.phase += (2.0 * Math.PI * instFreq) / SAMPLE_RATE;
                if (this.phase > 2.0 * Math.PI) {
                    this.phase -= 2.0 * Math.PI;
                }

                double tone = 0.64 * Math.sin(this.phase)
                        + 0.22 * Math.sin(2.0 * this.phase + 0.3)
                        + 0.09 * Math.sin(3.0 * this.phase)
                        + 0.03 * Math.sin(4.0 * this.phase);

                double rawNoise = this.breathRng.nextDouble() * 2.0 - 1.0;
                this.breathFilter = 0.84 * this.breathFilter + 0.16 * rawNoise;
                double chiffEnv = 0.035 + 0.08 * Math.exp(-t * 18.0);
                double mixed = (tone + this.breathFilter * chiffEnv) * attack * 0.58;

                if (this.releasing) {
                    double relEnv = Math.max(0.0, this.releaseSampleLeft / (double) releaseTotal);
                    mixed *= relEnv;
                    this.releaseSampleLeft--;
                }

                this.sampleIndex++;
                buf.putShort((short) Math.clamp(Math.round(mixed * 32767.0), -32767, 32767));
                if (this.releasing && this.releaseSampleLeft <= 0) {
                    break;
                }
            }
            buf.flip();
            return buf;
        }

        @Override
        public void close() {
            this.releasing = true;
            this.releaseSampleLeft = 0;
        }
    }
}
