import org.objectweb.asm.ClassReader;
import org.objectweb.asm.ClassWriter;
import org.objectweb.asm.commons.ClassRemapper;
import org.objectweb.asm.commons.SimpleRemapper;

import java.io.ByteArrayOutputStream;
import java.io.FileOutputStream;
import java.io.InputStream;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Paths;
import java.util.Enumeration;
import java.util.HashMap;
import java.util.Map;
import java.util.zip.ZipEntry;
import java.util.zip.ZipFile;
import java.util.zip.ZipOutputStream;

/**
 * Renames Minecraft 1.7.10's obfuscated client jar with MCP's old-format joined.srg: classes get the names mods use
 * ({@code net/minecraft/world/World}) and fields and methods their SRG ids ({@code func_147439_a}), which 1.7.10 mods are compiled
 * against. For compiling Portium's 1.7.10 layer against the real signatures; never shipped. Usage: RemapSrg IN.jar JOINED.srg OUT.jar
 * (needs ASM 9).
 */
public class RemapSrg {

    public static void main(String[] args) throws Exception {
        Map<String, String> mapping = new HashMap<>();
        for (String line : Files.readAllLines(Paths.get(args[1]), StandardCharsets.UTF_8)) {
            String[] parts = line.split(" ");
            switch (parts[0]) {
                case "CL:":
                    mapping.put(parts[1], parts[2]);
                    break;
                case "FD:": {
                    String from = parts[1];
                    String to = parts[2];
                    mapping.put(from.substring(0, from.lastIndexOf('/')) + "." + from.substring(from.lastIndexOf('/') + 1), to.substring(to.lastIndexOf('/') + 1));
                    break;
                }
                case "MD:": {
                    String from = parts[1];
                    String to = parts[3];
                    mapping.put(from.substring(0, from.lastIndexOf('/')) + "." + from.substring(from.lastIndexOf('/') + 1) + parts[2], to.substring(to.lastIndexOf('/') + 1));
                    break;
                }
                default:
                    break;
            }
        }
        SimpleRemapper remapper = new SimpleRemapper(mapping);
        int count = 0;
        try (ZipFile in = new ZipFile(args[0]); ZipOutputStream out = new ZipOutputStream(new FileOutputStream(args[2]))) {
            Enumeration<? extends ZipEntry> entries = in.entries();
            while (entries.hasMoreElements()) {
                ZipEntry entry = entries.nextElement();
                if (!entry.getName().endsWith(".class")) continue;
                ClassReader reader = new ClassReader(readBytes(in.getInputStream(entry)));
                ClassWriter writer = new ClassWriter(0);
                reader.accept(new ClassRemapper(writer, remapper), ClassReader.SKIP_CODE | ClassReader.SKIP_DEBUG);
                String name = remapper.map(reader.getClassName());
                out.putNextEntry(new ZipEntry(name + ".class"));
                out.write(writer.toByteArray());
                out.closeEntry();
                count++;
            }
        }
        System.out.println("remapped " + count + " classes");
    }

    private static byte[] readBytes(InputStream in) throws Exception {
        ByteArrayOutputStream out = new ByteArrayOutputStream();
        byte[] buffer = new byte[8192];
        for (int n; (n = in.read(buffer)) > 0; ) out.write(buffer, 0, n);
        in.close();
        return out.toByteArray();
    }
}
