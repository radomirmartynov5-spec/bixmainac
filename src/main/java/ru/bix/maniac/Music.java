package ru.bix.maniac;

import javazoom.jl.decoder.Bitstream;
import javazoom.jl.decoder.Decoder;
import javazoom.jl.decoder.Header;
import javazoom.jl.decoder.SampleBuffer;
import net.fabricmc.loader.api.FabricLoader;
import net.minecraft.client.MinecraftClient;
import net.minecraft.item.Items;
import net.minecraft.sound.SoundCategory;

import javax.sound.sampled.AudioFormat;
import javax.sound.sampled.AudioSystem;
import javax.sound.sampled.SourceDataLine;
import java.io.BufferedInputStream;
import java.io.IOException;
import java.io.InputStream;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.Random;
import java.util.stream.Stream;

/** Plays mp3 files from the game folder "comdat_songs" while combat mode is on. */
public final class Music {
    private static final Path FOLDER = FabricLoader.getInstance().getGameDir().resolve("comdat_songs");
    private static final List<Path> TRACKS = new ArrayList<>();
    private static final Random RANDOM = new Random();

    private static Playback playback;
    private static int index;
    private static int failures;

    static void init() {
        try {
            Files.createDirectories(FOLDER);
        } catch (IOException e) {
            BixManiacClient.LOG.warn("Cannot create {}", FOLDER, e);
        }
    }

    private static void refresh() {
        TRACKS.clear();
        try (Stream<Path> files = Files.list(FOLDER)) {
            files.filter(file -> file.getFileName().toString().toLowerCase(Locale.ROOT).endsWith(".mp3"))
                    .sorted()
                    .forEach(TRACKS::add);
        } catch (IOException e) {
            BixManiacClient.LOG.warn("Cannot read {}", FOLDER, e);
        }
    }

    /** Combat started: play a random song, then go on in order. */
    static void start() {
        stop();
        init();
        refresh();
        if (TRACKS.isEmpty()) {
            Toasts.add("Папка comdat_songs пуста", Items.JUKEBOX, false);
            return;
        }
        failures = 0;
        MinecraftClient.getInstance().getMusicTracker().stop();
        play(RANDOM.nextInt(TRACKS.size()));
    }

    static void stop() {
        if (playback != null) playback.cancelled = true;
        playback = null;
    }

    static void skip(int step) {
        if (playback == null) return;
        failures = 0;
        play(Math.floorMod(index + step, TRACKS.size()));
    }

    public static boolean isPlaying() {
        return playback != null;
    }

    static String title() {
        String name = TRACKS.get(index).getFileName().toString();
        return name.substring(0, name.length() - ".mp3".length());
    }

    static String position() {
        return (index + 1) + "/" + TRACKS.size();
    }

    static void tick(MinecraftClient client) {
        if (playback == null) return;
        playback.volume = volume(client);
        if (!playback.done) return;
        failures = playback.failed ? failures + 1 : 0;
        if (failures >= TRACKS.size()) {
            stop();
            Toasts.add("Не удалось прочитать mp3", Items.JUKEBOX, false);
            return;
        }
        play(Math.floorMod(index + 1, TRACKS.size()));
    }

    private static float volume(MinecraftClient client) {
        return client.options.getSoundVolume(SoundCategory.MASTER) * Config.get().musicVolume;
    }

    private static void play(int track) {
        stop();
        index = track;
        playback = new Playback(TRACKS.get(track));
        playback.volume = volume(MinecraftClient.getInstance());
        playback.start();
    }

    /** Decodes one mp3 on its own thread and writes it to the sound card. */
    private static final class Playback extends Thread {
        private final Path file;
        volatile float volume;
        volatile boolean cancelled;
        volatile boolean done;
        volatile boolean failed;

        Playback(Path file) {
            super("bix_maniac-music");
            this.file = file;
            setDaemon(true);
        }

        @Override
        public void run() {
            SourceDataLine line = null;
            int frames = 0;
            try (InputStream in = new BufferedInputStream(Files.newInputStream(file))) {
                Bitstream stream = new Bitstream(in);
                Decoder decoder = new Decoder();
                Header header;
                while (!cancelled && (header = stream.readFrame()) != null) {
                    SampleBuffer samples = (SampleBuffer) decoder.decodeFrame(header, stream);
                    if (line == null) {
                        AudioFormat format = new AudioFormat(samples.getSampleFrequency(), 16,
                                samples.getChannelCount(), true, false);
                        line = AudioSystem.getSourceDataLine(format);
                        line.open(format, format.getFrameSize() * 8192);
                        line.start();
                    }
                    short[] pcm = samples.getBuffer();
                    int length = samples.getBufferLength();
                    byte[] bytes = new byte[length * 2];
                    float gain = Math.clamp(volume, 0f, 1f);
                    for (int i = 0; i < length; i++) {
                        int value = (int) (pcm[i] * gain);
                        bytes[i * 2] = (byte) value;
                        bytes[i * 2 + 1] = (byte) (value >> 8);
                    }
                    line.write(bytes, 0, bytes.length);
                    stream.closeFrame();
                    frames++;
                }
                if (line != null && !cancelled) line.drain();
            } catch (Exception e) {
                BixManiacClient.LOG.warn("Cannot play {}", file, e);
                failed = true;
            } finally {
                if (line != null) line.close();
                if (frames == 0) failed = true;
                done = true;
            }
        }
    }
}
