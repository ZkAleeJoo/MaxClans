package org.zkaleejoo.database;

import org.bukkit.configuration.file.YamlConfiguration;
import org.bukkit.inventory.ItemStack;
import org.bukkit.util.io.BukkitObjectInputStream;

import java.io.*;
import java.util.Base64;

/** Keeps Paper's version-one NBT envelope and accepts the original Bukkit object stream. */
public final class ChestContents {
    private static final boolean NATIVE_ITEMS = supportsNativeItems();
    private static final int MAX_ENCODED = 32 * 1024 * 1024;
    private ChestContents() {}

    private static boolean supportsNativeItems() {
        try {
            ItemStack.class.getMethod("serializeAsBytes");
            return true;
        } catch (NoSuchMethodException absent) {
            return false;
        }
    }

    public static String encode(ItemStack[] items) throws IOException {
        if (items.length > 54) throw new IOException("Invalid chest size");
        if (!NATIVE_ITEMS) {
            YamlConfiguration yaml = new YamlConfiguration();
            yaml.set("size", items.length);
            for (int i = 0; i < items.length; i++) {
                if (items[i] != null && !items[i].getType().isAir()) yaml.set("items." + i, items[i]);
            }
            return bounded("yaml1\n" + yaml.saveToString());
        }
        ByteArrayOutputStream bytes = new ByteArrayOutputStream();
        try (DataOutputStream out = new DataOutputStream(bytes)) {
            out.writeByte(1);
            out.writeInt(items.length);
            for (ItemStack item : items) {
                byte[] data = item == null || item.getType().isAir() ? null : item.serializeAsBytes();
                out.writeInt(data == null ? 0 : data.length);
                if (data != null) out.write(data);
            }
        }
        return bounded(Base64.getEncoder().encodeToString(bytes.toByteArray()));
    }

    private static String bounded(String data) throws IOException {
        if (data.length() > MAX_ENCODED) throw new IOException("Chest data exceeds the supported size");
        return data;
    }

    public static ItemStack[] decode(String data) throws Exception {
        if (data == null || data.isEmpty()) return new ItemStack[0];
        bounded(data);
        if (data.startsWith("yaml1\n")) {
            YamlConfiguration yaml = new YamlConfiguration();
            yaml.loadFromString(data.substring(6));
            ItemStack[] items = new ItemStack[size(yaml.getInt("size", -1))];
            var section = yaml.getConfigurationSection("items");
            if (section != null) for (String key : section.getKeys(false)) {
                int slot = Integer.parseInt(key);
                if (slot < 0 || slot >= items.length || !(section.get(key) instanceof ItemStack item)) {
                    throw new IOException("Invalid stored chest item");
                }
                items[slot] = item;
            }
            return items;
        }
        byte[] bytes = Base64.getDecoder().decode(data.replaceAll("\\s", ""));
        if (bytes.length > 1 && bytes[0] == (byte) 0xac && bytes[1] == (byte) 0xed) return readLegacy(bytes);
        try (DataInputStream input = new DataInputStream(new ByteArrayInputStream(bytes))) {
            if (input.readUnsignedByte() != 1) throw new IOException("Unknown chest serialization version");
            ItemStack[] items = new ItemStack[size(input.readInt())];
            for (int i = 0; i < items.length; i++) {
                int length = input.readInt();
                if (length < 0 || length > input.available()) throw new IOException("Invalid item length");
                if (length != 0) {
                    if (!NATIVE_ITEMS) throw new IOException("This stored NBT chest requires a Paper-based server");
                    items[i] = ItemStack.deserializeBytes(input.readNBytes(length));
                }
            }
            if (input.available() != 0) throw new IOException("Unexpected trailing chest bytes");
            return items;
        }
    }

    private static int size(int slots) throws IOException {
        if (slots < 0 || slots > 54) throw new IOException("Invalid stored slot count: " + slots);
        return slots;
    }

    @SuppressWarnings("deprecation")
    private static ItemStack[] readLegacy(byte[] bytes) throws IOException, ClassNotFoundException {
        try (var input = new BukkitObjectInputStream(new ByteArrayInputStream(bytes))) {
            input.setObjectInputFilter(info -> {
                if (info.depth() > 64 || info.references() > 100000 || info.arrayLength() > 1000000)
                    return ObjectInputFilter.Status.REJECTED;
                Class<?> type = info.serialClass();
                if (type == null) return ObjectInputFilter.Status.UNDECIDED;
                while (type.isArray()) type = type.getComponentType();
                String name = type.getName();
                boolean allowed = type.isPrimitive() || name.startsWith("java.lang.") || name.startsWith("java.util.")
                        || name.startsWith("com.google.common.collect.") || name.equals("org.bukkit.util.io.Wrapper")
                        || (name.startsWith("org.bukkit.") && org.bukkit.configuration.serialization.ConfigurationSerializable.class.isAssignableFrom(type));
                return allowed ? ObjectInputFilter.Status.ALLOWED : ObjectInputFilter.Status.REJECTED;
            });
            ItemStack[] items = new ItemStack[size(input.readInt())];
            for (int i = 0; i < items.length; i++) items[i] = (ItemStack) input.readObject();
            return items;
        }
    }
}
