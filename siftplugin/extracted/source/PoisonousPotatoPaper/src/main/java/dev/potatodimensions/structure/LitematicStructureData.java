package dev.potatodimensions.structure;

import java.io.BufferedInputStream;
import java.io.DataInputStream;
import java.io.IOException;
import java.io.InputStream;
import java.util.ArrayList;
import java.util.List;
import java.util.zip.GZIPInputStream;

/** Immutable decoded form of the bundled McDonald's Litematic conversion. */
public final class LitematicStructureData {
    public record SignData(int x, int y, int z, List<String> lines) { }

    public record Decoration(
            int kind,
            double x, double y, double z,
            int blockX, int blockY, int blockZ,
            int facing,
            String itemOrVariant,
            int rotation,
            boolean invisible,
            boolean fixed
    ) { }

    private final int width;
    private final int height;
    private final int length;
    private final List<String> palette;
    private final short[] states;
    private final List<SignData> signs;
    private final List<Decoration> decorations;

    private LitematicStructureData(
            int width, int height, int length,
            List<String> palette, short[] states,
            List<SignData> signs, List<Decoration> decorations
    ) {
        this.width = width;
        this.height = height;
        this.length = length;
        this.palette = List.copyOf(palette);
        this.states = states.clone();
        this.signs = List.copyOf(signs);
        this.decorations = List.copyOf(decorations);
    }

    public static LitematicStructureData read(InputStream resource) throws IOException {
        try (DataInputStream input = new DataInputStream(new BufferedInputStream(new GZIPInputStream(resource)))) {
            byte[] magic = input.readNBytes(4);
            if (magic.length != 4 || magic[0] != 'P' || magic[1] != 'P' || magic[2] != 'S' || magic[3] != 'T') {
                throw new IOException("Invalid McDonald's structure resource header");
            }
            int version = input.readInt();
            if (version != 1) {
                throw new IOException("Unsupported McDonald's structure resource version: " + version);
            }
            int width = input.readInt();
            int height = input.readInt();
            int length = input.readInt();
            if (width <= 0 || height <= 0 || length <= 0 || (long) width * height * length > 2_000_000L) {
                throw new IOException("Invalid McDonald's structure dimensions");
            }

            int paletteSize = input.readInt();
            if (paletteSize < 1 || paletteSize > 4096) {
                throw new IOException("Invalid block-state palette size: " + paletteSize);
            }
            List<String> palette = new ArrayList<>(paletteSize);
            for (int i = 0; i < paletteSize; i++) {
                palette.add(input.readUTF());
            }

            int expected = width * height * length;
            int stateCount = input.readInt();
            if (stateCount != expected) {
                throw new IOException("Structure block count mismatch: expected " + expected + ", got " + stateCount);
            }
            short[] states = new short[stateCount];
            for (int i = 0; i < stateCount; i++) {
                int paletteIndex = input.readUnsignedShort();
                if (paletteIndex >= paletteSize) {
                    throw new IOException("Palette index out of bounds at state " + i);
                }
                states[i] = (short) paletteIndex;
            }

            int signCount = input.readInt();
            if (signCount < 0 || signCount > 4096) throw new IOException("Invalid sign count");
            List<SignData> signs = new ArrayList<>(signCount);
            for (int i = 0; i < signCount; i++) {
                int x = input.readInt();
                int y = input.readInt();
                int z = input.readInt();
                List<String> lines = new ArrayList<>(4);
                for (int line = 0; line < 4; line++) lines.add(input.readUTF());
                signs.add(new SignData(x, y, z, lines));
            }

            int entityCount = input.readInt();
            if (entityCount < 0 || entityCount > 10000) throw new IOException("Invalid decoration count");
            List<Decoration> decorations = new ArrayList<>(entityCount);
            for (int i = 0; i < entityCount; i++) {
                int kind = input.readUnsignedByte();
                double x = input.readDouble();
                double y = input.readDouble();
                double z = input.readDouble();
                int blockX = input.readInt();
                int blockY = input.readInt();
                int blockZ = input.readInt();
                int facing = input.readUnsignedByte();
                String type = input.readUTF();
                int rotation = 0;
                boolean invisible = false;
                boolean fixed = false;
                if (kind == 0) {
                    rotation = input.readUnsignedByte();
                    invisible = input.readBoolean();
                    fixed = input.readBoolean();
                } else if (kind != 1) {
                    throw new IOException("Unknown decoration kind " + kind);
                }
                decorations.add(new Decoration(kind, x, y, z, blockX, blockY, blockZ,
                        facing, type, rotation, invisible, fixed));
            }
            return new LitematicStructureData(width, height, length, palette, states, signs, decorations);
        }
    }

    public int width() { return width; }
    public int height() { return height; }
    public int length() { return length; }
    public int volume() { return states.length; }
    public int paletteIndex(int linearIndex) { return Short.toUnsignedInt(states[linearIndex]); }
    public String blockState(int linearIndex) { return palette.get(paletteIndex(linearIndex)); }
    public List<String> palette() { return palette; }
    public List<SignData> signs() { return signs; }
    public List<Decoration> decorations() { return decorations; }
}
