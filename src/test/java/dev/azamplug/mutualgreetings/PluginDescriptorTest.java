package dev.azamplug.mutualgreetings;

import org.bukkit.configuration.file.YamlConfiguration;
import org.junit.jupiter.api.Test;

import java.io.IOException;
import java.io.InputStream;
import java.io.InputStreamReader;
import java.nio.charset.StandardCharsets;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

class PluginDescriptorTest {
    @Test
    void sexIsAnAliasForTheSocialCommand() throws IOException {
        try (InputStream descriptor = getClass().getClassLoader().getResourceAsStream("plugin.yml")) {
            assertNotNull(descriptor, "plugin.yml must be on the test classpath");
            YamlConfiguration plugin = YamlConfiguration.loadConfiguration(
                    new InputStreamReader(descriptor, StandardCharsets.UTF_8));

            assertTrue(plugin.isConfigurationSection("commands.social"));
            assertEquals(List.of("sex"), plugin.getStringList("commands.social.aliases"));
        }
    }
}
