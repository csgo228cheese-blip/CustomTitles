package dev.serverdev.customtitles.domain;

import static org.assertj.core.api.Assertions.assertThat;

import java.nio.charset.StandardCharsets;
import java.util.Base64;
import org.junit.jupiter.api.Test;

class HeadSpecTest {

    private static String textureJson(String url) {
        return Base64.getEncoder().encodeToString(
                ("{\"textures\":{\"SKIN\":{\"url\":\"" + url + "\"}}}").getBytes(StandardCharsets.UTF_8));
    }

    @Test
    void parsesSelfMaterialAndPlayerHeads() {
        assertThat(HeadSpec.parse("self")).contains(new HeadSpec(HeadSpec.Kind.SELF, "", null));
        assertThat(HeadSpec.parse("material:GOLD_INGOT"))
                .contains(new HeadSpec(HeadSpec.Kind.MATERIAL, "GOLD_INGOT", null));
        assertThat(HeadSpec.parse("player:Notch"))
                .contains(new HeadSpec(HeadSpec.Kind.PLAYER, "Notch", null));
        assertThat(HeadSpec.parse("Notch"))
                .contains(new HeadSpec(HeadSpec.Kind.PLAYER, "Notch", null));
    }

    @Test
    void parsesTextureBase64UrlAndSignature() {
        String value = textureJson("http://example.com/skin.png");
        HeadSpec encoded = HeadSpec.parse("texture:" + value + "|sig==").orElseThrow();
        assertThat(encoded.kind()).isEqualTo(HeadSpec.Kind.TEXTURE);
        assertThat(encoded.value()).isEqualTo(value);
        assertThat(encoded.signature()).isEqualTo("sig==");
        assertThat(HeadSpec.isValidTexture(value)).isTrue();

        HeadSpec url = HeadSpec.parse("texture:https://example.com/skin.png").orElseThrow();
        assertThat(url.kind()).isEqualTo(HeadSpec.Kind.TEXTURE);
        String converted = HeadSpec.textureValue(url.value());
        String decoded = new String(Base64.getDecoder().decode(converted), StandardCharsets.UTF_8);
        assertThat(decoded).contains("https://example.com/skin.png");
        assertThat(HeadSpec.isValidTexture(converted)).isTrue();
    }

    @Test
    void rejectsInvalidHeads() {
        assertThat(HeadSpec.parse(null)).isEmpty();
        assertThat(HeadSpec.parse("  ")).isEmpty();
        assertThat(HeadSpec.parse("material:")).isEmpty();
        assertThat(HeadSpec.parse("texture:")).isEmpty();
        assertThat(HeadSpec.parse("texture:not-base64!")).isEmpty();
        assertThat(HeadSpec.parse("texture:" + Base64.getEncoder().encodeToString("not json".getBytes(StandardCharsets.UTF_8))))
                .isEmpty();
        assertThat(HeadSpec.parse("player:bad name")).isEmpty();
        assertThat(HeadSpec.parse("oraxen:foo")).isEmpty();
    }
}
