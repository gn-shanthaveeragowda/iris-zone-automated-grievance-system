package com.iriszone.i18n;

import org.junit.jupiter.api.Test;

import java.io.IOException;
import java.io.InputStream;
import java.io.InputStreamReader;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.util.Properties;
import java.util.regex.Matcher;
import java.util.regex.Pattern;
import java.util.stream.Stream;

import static org.assertj.core.api.Assertions.assertThat;

class I18nBundleTest {

    private static Properties load(String name) throws IOException {
        Properties p = new Properties();
        try (InputStream in = Files.newInputStream(Paths.get("src/main/resources/" + name));
             InputStreamReader reader = new InputStreamReader(in, StandardCharsets.UTF_8)) {
            p.load(reader);
        }
        return p;
    }

    @Test
    void englishAndKannadaBundles_haveTheSameKeys() throws IOException {
        Properties en = load("messages.properties");
        Properties kn = load("messages_kn.properties");
        assertThat(kn.stringPropertyNames()).isEqualTo(en.stringPropertyNames());
    }

    @Test
    void kannadaValues_areNotBlank_andStatusLabelsAreKannada() throws IOException {
        Properties kn = load("messages_kn.properties");
        for (String key : kn.stringPropertyNames()) {
            assertThat(kn.getProperty(key)).as(key).isNotBlank();
        }
        assertThat(kn.getProperty("status.PENDING")).isEqualTo("ಬಾಕಿಯಿದೆ");
        assertThat(kn.getProperty("status.IN_PROGRESS")).isEqualTo("ಪ್ರಗತಿಯಲ್ಲಿದೆ");
        assertThat(kn.getProperty("status.RESOLVED")).isEqualTo("ಪರಿಹರಿಸಲಾಗಿದೆ");
        assertThat(kn.getProperty("status.REJECTED")).isEqualTo("ತಿರಸ್ಕರಿಸಲಾಗಿದೆ");
    }

    @Test
    void messageArguments_matchBetweenLanguages() throws IOException {
        Properties en = load("messages.properties");
        Properties kn = load("messages_kn.properties");
        Pattern arg = Pattern.compile("\\{(\\d)[,}]");
        for (String key : en.stringPropertyNames()) {
            if (key.startsWith("jakarta.validation")) continue;
            assertThat(args(arg, kn.getProperty(key))).as(key).isEqualTo(args(arg, en.getProperty(key)));
        }
    }

    private static String args(Pattern arg, String value) {
        StringBuilder sb = new StringBuilder();
        Matcher m = arg.matcher(value);
        java.util.TreeSet<String> set = new java.util.TreeSet<>();
        while (m.find()) set.add(m.group(1));
        sb.append(set);
        return sb.toString();
    }

    @Test
    void everyTemplateMessageKey_existsInBothBundles() throws IOException {
        Properties en = load("messages.properties");
        Properties kn = load("messages_kn.properties");
        Pattern key = Pattern.compile("#\\{([A-Za-z0-9_.]+)");
        Pattern msg = Pattern.compile("@i18n\\.msg\\('([^']+)'");
        try (Stream<Path> files = Files.walk(Paths.get("src/main/resources/templates"))) {
            for (Path file : (Iterable<Path>) files.filter(f -> f.toString().endsWith(".html"))::iterator) {
                String html = Files.readString(file);
                for (Pattern p : new Pattern[]{key, msg}) {
                    Matcher m = p.matcher(html);
                    while (m.find()) {
                        assertThat(en.containsKey(m.group(1))).as(file + " -> " + m.group(1) + " (en)").isTrue();
                        assertThat(kn.containsKey(m.group(1))).as(file + " -> " + m.group(1) + " (kn)").isTrue();
                    }
                }
            }
        }
    }
}
