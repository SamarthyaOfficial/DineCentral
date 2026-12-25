package com.dinecentral.search;

import static org.assertj.core.api.Assertions.assertThat;

import org.junit.jupiter.api.Test;

/** The slang dictionary: the safety net for words a small English model may not know. */
class MoodQueryExpanderTest {

    private final MoodQueryExpander expander = new MoodQueryExpander();

    @Test
    void translatesHindiSlangTypedInEnglishLetters() {
        assertThat(expander.expand("something chatpata").wantedTags()).containsExactlyInAnyOrder("spicy", "tangy");
        assertThat(expander.expand("TEEKHA").wantedTags()).contains("spicy");
        assertThat(expander.expand("meetha").wantedTags()).contains("sweet", "dessert");
    }

    @Test
    void understandsMultiWordPhrases() {
        assertThat(expander.expand("I need a sugar rush").wantedTags()).contains("sugar-rush", "sweet", "dessert");
        assertThat(expander.expand("some comfort food please").wantedTags()).contains("comfort", "hearty");
        assertThat(expander.expand("something to cool me down").wantedTags()).contains("refreshing", "cold");
    }

    @Test
    void picksUpPlainTasteWordsDirectly() {
        assertThat(expander.expand("creamy and cheesy").wantedTags()).containsExactlyInAnyOrder("creamy", "cheesy");
    }

    @Test
    void matchesWholeWordsOnly() {
        assertThat(expander.expand("selfish hotdog").wantedTags()).isEmpty(); // "fish" is inside "selfish"
        assertThat(expander.expand("fish").wantedTags()).contains("seafood");
    }

    @Test
    void addsTheTasteWordsToTheTextThatGetsEmbedded() {
        var e = expander.expand("chatpata");
        assertThat(e.textToEmbed()).startsWith("chatpata").contains("Taste:").contains("spicy").contains("tangy");
    }

    @Test
    void leavesUnknownTextAloneWithNoTags() {
        var e = expander.expand("tiramisu");
        assertThat(e.wantedTags()).isEmpty();
        assertThat(e.textToEmbed()).isEqualTo("tiramisu");
    }
}
