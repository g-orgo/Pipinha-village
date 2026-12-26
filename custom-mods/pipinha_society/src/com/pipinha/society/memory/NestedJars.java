package com.pipinha.society.memory;

import java.io.IOException;
import java.io.InputStream;
import java.lang.invoke.MethodHandle;
import java.lang.invoke.MethodHandles;
import java.lang.invoke.MethodType;
import java.lang.reflect.Field;
import java.lang.reflect.Modifier;
import java.nio.channels.FileChannel;
import java.nio.channels.SeekableByteChannel;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardCopyOption;
import java.nio.file.StandardOpenOption;
import java.nio.file.spi.FileSystemProvider;
import java.security.MessageDigest;
import java.util.ArrayDeque;
import java.util.Arrays;
import java.util.Collection;
import java.util.Collections;
import java.util.HashMap;
import java.util.HexFormat;
import java.util.IdentityHashMap;
import java.util.Map;
import java.util.Optional;
import java.util.Set;
import java.util.stream.Stream;

/**
 * Moves the jars packed inside other jars from memory to disk. The mod loader opens each one through the zip
 * of its parent, and the JDK then keeps the whole jar in a byte[], one copy per file system (three each).
 * Each jar is written once to the cache folder and the zip file systems read it from there.
 * The old channel still works for a read in progress, so this can run while the game loads.
 */
public final class NestedJars {
    private static final String MEMORY_CHANNEL = "jdk.nio.zipfs.ByteArrayChannel";

    public record Result(int channels, int files, long bytes) {}

    private final MethodHandles.Lookup lookup;
    private final MethodHandle fieldOffset;
    private final MethodHandle putReference;
    private final MethodHandle uninterruptible;
    private final Path cache;
    private final Map<Object, FileChannel> moved = new IdentityHashMap<>();
    private final Map<String, FileChannel> files = new HashMap<>();
    private int channels;
    private long bytes;

    private NestedJars(Path cache) throws Throwable {
        this.cache = cache;
        Field theUnsafe = sun.misc.Unsafe.class.getDeclaredField("theUnsafe");
        theUnsafe.setAccessible(true);
        sun.misc.Unsafe unsafe = (sun.misc.Unsafe) theUnsafe.get(null);
        Field impl = MethodHandles.Lookup.class.getDeclaredField("IMPL_LOOKUP");
        lookup = (MethodHandles.Lookup) unsafe.getObject(unsafe.staticFieldBase(impl), unsafe.staticFieldOffset(impl));
        // The public Unsafe refuses fields of records, and one of the holders is a record.
        Class<?> internal = Class.forName("jdk.internal.misc.Unsafe");
        Object internalUnsafe = lookup.findStatic(internal, "getUnsafe", MethodType.methodType(internal)).invoke();
        fieldOffset = lookup.findVirtual(internal, "objectFieldOffset", MethodType.methodType(long.class, Field.class)).bindTo(internalUnsafe);
        putReference = lookup.findVirtual(internal, "putReferenceVolatile", MethodType.methodType(void.class, Object.class, long.class, Object.class)).bindTo(internalUnsafe);
        uninterruptible = lookup.findVirtual(Class.forName("sun.nio.ch.FileChannelImpl"), "setUninterruptible", MethodType.methodType(void.class));
    }

    /** Scans every open mod file system and moves what is still in memory. Meant to run once: it drops cached jars it did not find. */
    public static Result moveToDisk(Path cache) throws Throwable {
        Files.createDirectories(cache);
        NestedJars run = new NestedJars(cache);
        run.scan();
        if (run.channels > 0) prune(cache, run.files.keySet());
        return new Result(run.channels, run.files.size(), run.bytes);
    }

    /** Deletes cached jars that no open file system uses (mods that left or changed version). */
    private static void prune(Path cache, Set<String> keep) throws IOException {
        try (Stream<Path> list = Files.list(cache)) {
            for (Path file : list.toList()) {
                if (!keep.contains(file.getFileName().toString())) Files.deleteIfExists(file);
            }
        }
    }

    private void scan() throws Throwable {
        Set<Object> seen = Collections.newSetFromMap(new IdentityHashMap<>());
        ArrayDeque<Object> queue = new ArrayDeque<>();
        for (FileSystemProvider provider : FileSystemProvider.installedProviders()) queue.add(provider);
        while (!queue.isEmpty()) {
            Object holder = queue.poll();
            if (!seen.add(holder)) continue;
            if (holder instanceof Map<?, ?> map) {
                addAll(queue, map.values());
            } else if (holder instanceof Collection<?> list) {
                addAll(queue, list);
            } else if (holder instanceof Optional<?> optional) {
                optional.ifPresent(queue::add);
            } else {
                scanFields(holder, queue);
            }
        }
    }

    private static void addAll(ArrayDeque<Object> queue, Collection<?> values) {
        for (Object value : values.toArray()) if (value != null) queue.add(value);
    }

    private void scanFields(Object holder, ArrayDeque<Object> queue) throws Throwable {
        for (Class<?> type = holder.getClass(); type != null && isLoaderClass(type.getName()); type = type.getSuperclass()) {
            boolean zip = type.getName().equals("jdk.nio.zipfs.ZipFileSystem");
            for (Field field : type.getDeclaredFields()) {
                if (Modifier.isStatic(field.getModifiers()) || field.getType().isPrimitive()) continue;
                boolean channel = SeekableByteChannel.class.isAssignableFrom(field.getType());
                if (zip && !channel) continue;   // its other fields are the entry index, large and of no use here
                Object value = lookup.unreflectGetter(field).invoke(holder);
                if (value == null) continue;
                if (!channel) {
                    queue.add(value);
                } else if (value.getClass().getName().equals(MEMORY_CHANNEL)) {
                    FileChannel file = onDisk(value);
                    putReference.invoke(holder, (long) fieldOffset.invoke(field), (Object) file);
                }
            }
        }
    }

    private static boolean isLoaderClass(String name) {
        return name.startsWith("cpw.mods.niofs.") || name.startsWith("cpw.mods.jarhandling.")
                || name.startsWith("net.neoforged.jarjar.") || name.startsWith("jdk.nio.zipfs.Zip");
    }

    private FileChannel onDisk(Object channel) throws Throwable {
        FileChannel known = moved.get(channel);
        if (known != null) return known;
        byte[] data = (byte[]) get(channel, "buf");
        int length = (int) get(channel, "last");
        MessageDigest sha = MessageDigest.getInstance("SHA-1");
        sha.update(data, 0, length);
        String name = HexFormat.of().formatHex(sha.digest()) + ".jar";
        FileChannel file = files.get(name);
        if (file == null) {
            Path path = cache.resolve(name);
            if (!sameContent(path, data, length)) write(path, data, length);
            file = FileChannel.open(path, StandardOpenOption.READ);
            // As the mod loader does with its own jars: an interrupted thread must not close the file for everybody.
            uninterruptible.invoke(file);
            files.put(name, file);
        }
        moved.put(channel, file);
        channels++;
        bytes += data.length;
        return file;
    }

    private Object get(Object target, String field) throws Throwable {
        return lookup.unreflectGetter(target.getClass().getDeclaredField(field)).invoke(target);
    }

    private static void write(Path path, byte[] data, int length) throws IOException {
        Path part = Files.createTempFile(path.getParent(), "new", ".part");
        try (var out = Files.newOutputStream(part)) {
            out.write(data, 0, length);
        }
        Files.move(part, path, StandardCopyOption.REPLACE_EXISTING);
    }

    private static boolean sameContent(Path path, byte[] data, int length) throws IOException {
        if (!Files.isRegularFile(path) || Files.size(path) != length) return false;
        byte[] buffer = new byte[1 << 16];
        int at = 0;
        try (InputStream in = Files.newInputStream(path)) {
            for (int n; (n = in.read(buffer)) > 0; at += n) {
                if (!Arrays.equals(buffer, 0, n, data, at, at + n)) return false;
            }
        }
        return at == length;
    }
}
