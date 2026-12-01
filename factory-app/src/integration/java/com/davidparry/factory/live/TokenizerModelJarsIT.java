package com.davidparry.factory.live;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.concurrent.TimeUnit;
import java.util.function.BiConsumer;
import java.util.stream.Collectors;
import java.util.stream.IntStream;
import java.util.stream.Stream;

import com.integrallis.models.api.Tokenizer;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.Timeout;
import org.modeljars.ModelJar;
import org.modeljars.ModelJarDecisionRuntime;
import org.modeljars.ModelJarRuntime;
import org.modeljars.ModelJars;
import org.modeljars.ModelLoadOptions;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.test.context.SpringBootTest;

import com.davidparry.factory.adapter.llm.GuardedChatClientFactory;
import com.davidparry.factory.adapter.llm.ModelProvider;
import com.davidparry.factory.adapter.llm.ResolvedModel;
import com.davidparry.factory.domain.agent.ModelRole;

import static org.assertj.core.api.Assertions.assertThat;

/**
 * The tokenizers of the models the application runs inside this JVM, opened through ModelJars as the
 * judge and the screen open them. Integrallis models 0.5.23 skips the start-of-sequence token whenever
 * it decodes, and takes token 1 for it in a GGUF file that names none. In Qwen3.5's vocabulary token 1
 * is a bare double quote, so that model's JSON loses its closing quotes
 * (github.com/integrallis/models/issues/493). The Qwen3 files name their own start token, so on the
 * models {@code application.yml} ships, no character a requirement, an answer or a verdict is written
 * in is that token, and each of those texts decodes as it was written. The judge's replies are
 * decoded with the tokenizer its runtime gives; the screen only encodes, and reads no text back.
 *
 * <p>Opt-in with {@code mvn verify -Pmodeljars -pl factory-app -am -Dchapters.skip=true}, which
 * starts the test JVM with the Vector API and native access. It downloads the weights, 5 GB, into
 * {@code ~/.modeljars/cache} unless the judge already has. Check another packaged marker in place of
 * both with {@code -Dlive.tokenizer.model}: while the bug is open, Qwen3.5 4B fails here.
 */
@SpringBootTest(properties = "spring.config.location=classpath:/")
@Timeout(value = 30, unit = TimeUnit.MINUTES)
class TokenizerModelJarsIT {

    private static final Logger log = LoggerFactory.getLogger(TokenizerModelJarsIT.class);

    /** The tokenizer comes from the GGUF file whatever the window, so the smallest a profile uses will do. */
    private static final int WINDOW = 4096;

    /** Printable ASCII, then characters beyond it that requirements and answers are written in. */
    private static final String CHARACTERS = IntStream.rangeClosed(' ', '~')
        .mapToObj(Character::toString)
        .collect(Collectors.joining()) + "€£¥äöüßéèçñ—–“”‘’…•°±×÷µ";

    /** A reply of the judge's. Qwen3.5 writes a closing quote followed by a space, a line break or a brace as the token 0.5.23 drops. */
    private static final String VERDICT = """
            {
              "status": "NEEDS_CLARIFICATION",
              "confidence": 0.4,
              "missing": [
                "Retention period duration"
              ],
              "criteriaChecklist": [],
              "rationale": "The story says \\"keep the data\\" but not for how long"
            }""";

    @Autowired
    private GuardedChatClientFactory models;

    @Value("${factory.screen.model}")
    private String screenModel;

    @Test
    void noCharacterTheTextsAreWrittenInIsTheTokenTheDecoderSkips() {
        eachTokenizer((name, tokenizer) -> {
            List<String> lost = new ArrayList<>();
            CHARACTERS.codePoints().mapToObj(Character::toString).forEach(character -> {
                int[] tokens = tokenizer.encode(character);
                if (Arrays.stream(tokens).anyMatch(token -> token == tokenizer.bosToken())
                        || !tokenizer.decode(tokens).equals(character)) {
                    lost.add(character + " " + Arrays.toString(tokens));
                }
            });
            log.info("{}: start token {}, which decodes as [{}]; characters that do not survive: {}", name,
                    tokenizer.bosToken(), tokenizer.decode(tokenizer.bosToken()), lost);
            assertThat(lost).as("%s: characters that encode to the start token %d, which the decoder skips, or "
                    + "otherwise decode as something else", name, tokenizer.bosToken()).isEmpty();
        });
    }

    @Test
    void requirementsAnswersAndVerdictsDecodeAsTheyWereWritten() {
        List<String> texts = Stream
            .concat(Stream.of(GoldenSet.COMPLETE_STORY, GoldenSet.UNDEFINED_RETENTION, GoldenSet.CONTRADICTORY_SHIPPING,
                    VERDICT, VERDICT.replaceAll("\\s+", " ")), ScreenSet.CASES.stream().map(ScreenSet.Case::text))
            .toList();
        eachTokenizer((name, tokenizer) -> {
            Map<String, String> changed = new LinkedHashMap<>();
            for (String text : texts) {
                String decoded = tokenizer.decode(tokenizer.encode(text));
                if (!decoded.equals(text)) {
                    changed.put(text, decoded);
                }
            }
            log.info("{}: {} of {} texts decode as they were written", name, texts.size() - changed.size(),
                    texts.size());
            assertThat(changed).as("%s: texts, each with what it decodes as", name).isEmpty();
        });
    }

    /** {@code check} on the judge's model as its chat runtime opens it, then on the screen's as its decision runtime does. */
    private void eachTokenizer(BiConsumer<String, Tokenizer> check) {
        String chosen = System.getProperty("live.tokenizer.model");
        ResolvedModel judge = this.models.resolve(ModelRole.DECISION);
        String screen = chosen != null ? chosen : this.screenModel;
        ModelLoadOptions options = ModelLoadOptions.builder().maxContextLength(WINDOW).build();
        if (chosen != null || judge.provider() == ModelProvider.MODELJARS) {
            String model = chosen != null ? chosen : judge.model();
            try (ModelJarRuntime runtime = ModelJars.openRuntime(ModelJar.of(model), options)) {
                check.accept("the judge's " + model, runtime.tokenizer());
            }
        }
        try (ModelJarDecisionRuntime runtime = ModelJars.openDecisionRuntime(ModelJar.of(screen), options, 1.0)) {
            check.accept("the screen's " + screen, runtime.backend().tokenizer());
        }
    }
}
