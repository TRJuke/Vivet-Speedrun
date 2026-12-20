package com.vivet.speedrun;

import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;

import org.junit.jupiter.api.Test;
import org.objectweb.asm.AnnotationVisitor;
import org.objectweb.asm.ClassReader;
import org.objectweb.asm.ClassVisitor;
import org.objectweb.asm.Opcodes;
import org.objectweb.asm.Type;

import java.io.InputStream;
import java.io.InputStreamReader;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertTrue;

class EveryMixinAppliesTest {
    @Test
    void everyMixinApplies() throws Exception {
        ClassLoader loader = EveryMixinAppliesTest.class.getClassLoader();
        JsonObject config;
        try (InputStream in = loader.getResourceAsStream("vivet_speedrun.mixins.json")) {
            config = JsonParser.parseReader(new InputStreamReader(in, StandardCharsets.UTF_8)).getAsJsonObject();
        }
        String pkg = config.get("package").getAsString();
        List<String> failed = new ArrayList<>();
        int checked = 0;
        for (String side : new String[] {"mixins", "client", "server"}) {
            if (!config.has(side)) continue;
            for (JsonElement name : config.getAsJsonArray(side)) {
                String mixin = pkg + "." + name.getAsString();
                for (String target : targetsOf(loader, mixin)) {
                    checked++;
                    try {
                        Class.forName(target, false, loader);
                    } catch (Throwable error) {
                        Throwable root = error;
                        while (root.getCause() != null) root = root.getCause();
                        failed.add(mixin + " -> " + target + ": " + root);
                    }
                }
            }
        }
        assertTrue(checked > 0, "no mixin targets found");
        assertTrue(failed.isEmpty(), "mixins that do not apply:\n" + String.join("\n", failed));
    }

    private static List<String> targetsOf(ClassLoader loader, String mixin) throws Exception {
        List<String> out = new ArrayList<>();
        try (InputStream in = loader.getResourceAsStream(mixin.replace('.', '/') + ".class")) {
            new ClassReader(in).accept(new ClassVisitor(Opcodes.ASM9) {
                @Override
                public AnnotationVisitor visitAnnotation(String descriptor, boolean visible) {
                    if (!"Lorg/spongepowered/asm/mixin/Mixin;".equals(descriptor)) return null;
                    return new AnnotationVisitor(Opcodes.ASM9) {
                        @Override
                        public AnnotationVisitor visitArray(String name) {
                            return new AnnotationVisitor(Opcodes.ASM9) {
                                @Override
                                public void visit(String unused, Object value) {
                                    if (value instanceof Type type) out.add(type.getClassName());
                                    else if (value instanceof String text) out.add(text.replace('/', '.'));
                                }
                            };
                        }
                    };
                }
            }, ClassReader.SKIP_CODE);
        }
        return out;
    }
}
