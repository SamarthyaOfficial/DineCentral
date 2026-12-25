# 0017: Food assistant: safety rules in code, the AI model only picks and words

**Status:** accepted and built

**Context:** Customers with a medical condition or allergy (diabetes, high blood pressure, acid reflux, nut allergy...) want dish suggestions. A language model alone can sound sure and be wrong, and a wrong answer about an allergen can hurt someone.

**Decision:** two layers, and only the first decides what is allowed.
1. **Deterministic rules** (`Condition`, `DietRules`): each condition is a predicate over per-dish facts stored in `dish_diet` (spice, sugar, salt, fat, fried, and flags for dairy, gluten, nuts, egg, shellfish, fish, caffeine). The whole menu is filtered with these. A dish without diet data is never suggested for a condition.
2. **Optional Claude layer** (`AnthropicAssistantLlm`, official Anthropic Java SDK): receives only the filtered list, picks up to 6 dishes and writes a short reply as JSON. Every dish id it returns is intersected with the list it was given. If it errors, refuses, returns unreadable JSON, or names nothing usable, the built-in template answer is used. With no `ANTHROPIC_API_KEY` the AI is simply off.

Conditions come from tick-boxes and from keyword detection in the typed text (`ConditionDetector`), which errs toward more restriction.

**Answering questions (2026-12-26):** the model now also answers plain questions about dishes, ingredients and pairings, not only "what should I eat". It gets the approved dishes with their descriptions and flags, plus the *names* of the unsuitable ones so it can say "that one does not suit you". A reply may recommend nothing (a pure answer); a reply naming only unapproved ids is still thrown away. The trade-off: the free text of an answer is not machine-checked, so the prompt, the word limit and the disclaimer are the guard for what it *says*; the dish cards shown are still enforced by code.

**Why not let the model decide?** Rules are testable, repeatable and auditable ("why was this dish shown?" has an exact answer); a model is none of these. The model adds value where rules cannot: understanding what the person feels like eating and phrasing a friendly answer.

**Other choices:**
- Needs a login and is limited to 20 questions per 10 minutes per person (cost and abuse control).
- Nothing identifying (name, email, account) is sent to the model; the conversation is not stored by us. The page tells people their text goes to Anthropic when the AI is on.
- The model sees our system prompt, the condition labels and the dish list; the person's text is in the user turn and the prompt tells it to treat that text as requests, not instructions. Prompt injection cannot add a dish outside the approved list, because the list is enforced in code afterwards.
- Model id defaults to `claude-opus-5-5` (`ANTHROPIC_MODEL` overrides it; a smaller model is cheaper). Effort is set to low: a menu answer needs little reasoning.
- Mood search ranks the allowed dishes by what was asked; no more than two per category are shown, for variety.

**Honest limits:**
- **The dish facts are estimates** I wrote from names and descriptions, not tested nutrition data or verified recipes. A real restaurant must replace them. This is stated in the migration, the answers' disclaimer and the study guide.
- "Diabetes" filters on sugar only, not total carbohydrates, portion size or glycaemic load.
- No rule covers cross-contamination; the answer always tells people to confirm with staff.
- Conditions beyond the list (kidney disease, pregnancy, medication interactions) are out of scope.
- Keyword detection can miss unusual wording; it has no understanding of negation ("I do not have diabetes" still applies the diabetes rule, which is the safe direction).
- Replies from the model are free text; we cap the length and add the disclaimer, but we do not verify the wording beyond the dish list.
