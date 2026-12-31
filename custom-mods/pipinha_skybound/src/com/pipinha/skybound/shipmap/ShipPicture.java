package com.pipinha.skybound.shipmap;

import java.io.ByteArrayOutputStream;
import java.nio.ByteBuffer;
import java.util.Arrays;
import java.util.List;
import java.util.zip.DataFormatException;
import java.util.zip.Deflater;
import java.util.zip.Inflater;
import net.minecraft.core.Direction;
import net.minecraft.core.registries.Registries;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.world.level.block.Block;
import org.joml.Vector3d;

/**
 * A contraption seen from one of its six sides: the outermost block of each column and how far out it is. The side is
 * the one that points up, so what turns around a lying axis (a windmill, a propeller) is also seen from above.
 *
 * @param side the side seen; the columns run along its axis
 * @param minU first column on the first of the other two axes, in the order x, y, z
 * @param minV first column on the last of the other two axes
 * @param middle halfway between the two ends of the contraption along the axis of the side
 * @param cells for each column, u first, a short with the number of the block in the palette, 0 for none, and a short
 *     with how far out it is; deflated
 */
public record ShipPicture(Direction side, int minU, int minV, int width, int height, double middle,
        List<Block> palette, byte[] cells) {
    /** A clientbound payload holds 1 MiB. */
    static final int MAX_BYTES = 1_000_000;
    private static final int CELL_BYTES = 4;

    static final StreamCodec<RegistryFriendlyByteBuf, ShipPicture> CODEC = StreamCodec.of(
            (buffer, picture) -> {
                buffer.writeEnum(picture.side);
                buffer.writeVarInt(picture.minU);
                buffer.writeVarInt(picture.minV);
                buffer.writeVarInt(picture.width);
                buffer.writeVarInt(picture.height);
                buffer.writeDouble(picture.middle);
                ByteBufCodecs.registry(Registries.BLOCK).apply(ByteBufCodecs.list()).encode(buffer, picture.palette);
                buffer.writeByteArray(picture.cells);
            },
            buffer -> new ShipPicture(buffer.readEnum(Direction.class), buffer.readVarInt(), buffer.readVarInt(),
                    buffer.readVarInt(), buffer.readVarInt(), buffer.readDouble(),
                    ByteBufCodecs.registry(Registries.BLOCK).apply(ByteBufCodecs.list()).decode(buffer),
                    buffer.readByteArray(MAX_BYTES)));

    static byte[] pack(short[] blocks, short[] depths) {
        ByteBuffer raw = ByteBuffer.allocate(blocks.length * CELL_BYTES);
        raw.asShortBuffer().put(blocks).put(depths);
        Deflater deflater = new Deflater(Deflater.BEST_SPEED);
        try {
            deflater.setInput(raw.array());
            deflater.finish();
            ByteArrayOutputStream packed = new ByteArrayOutputStream();
            byte[] chunk = new byte[4096];
            while (!deflater.finished()) {
                packed.write(chunk, 0, deflater.deflate(chunk));
            }
            return packed.toByteArray();
        } finally {
            deflater.end();
        }
    }

    /** The numbers of the blocks, then the depths. */
    public short[][] unpack() {
        int size = width * height;
        byte[] raw = new byte[size * CELL_BYTES];
        Inflater inflater = new Inflater();
        try {
            inflater.setInput(cells);
            int read = 0;
            while (read < raw.length && !inflater.finished()) {
                int count = inflater.inflate(raw, read, raw.length - read);
                if (count == 0) {
                    break;
                }
                read += count;
            }
        } catch (DataFormatException e) {
            throw new IllegalStateException("Broken contraption picture", e);
        } finally {
            inflater.end();
        }
        short[] blocks = new short[size];
        short[] depths = new short[size];
        ByteBuffer.wrap(raw).asShortBuffer().get(blocks).get(depths);
        return new short[][] {blocks, depths};
    }

    /** A point of the picture, in columns from its corner, as a position in the contraption. */
    public Vector3d at(double u, double v) {
        double first = minU + u;
        double last = minV + v;
        return switch (side.getAxis()) {
            case X -> new Vector3d(middle, first, last);
            case Y -> new Vector3d(first, middle, last);
            case Z -> new Vector3d(first, last, middle);
        };
    }

    boolean sameAs(ShipPicture other) {
        return other != null && side == other.side && minU == other.minU && minV == other.minV && width == other.width
                && height == other.height && middle == other.middle && palette.equals(other.palette)
                && Arrays.equals(cells, other.cells);
    }
}
