package com.dinecentral.assistant;

import com.dinecentral.menu.MenuItemDto;
import jakarta.validation.Valid;
import jakarta.validation.constraints.AssertTrue;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotEmpty;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;
import java.math.BigDecimal;
import java.util.List;

/** Request and response shapes of the food assistant API. */
public final class AssistantDtos {

    private AssistantDtos() {
    }

    public record TurnRequest(
            @NotBlank @Pattern(regexp = "user|assistant", message = "role must be user or assistant") String role,
            @NotBlank @Size(max = 2000, message = "That message is too long") String content) {

        /** The 500 limit is for what a PERSON types. Earlier AI answers, sent back as context, can be longer. */
        @AssertTrue(message = "Messages can be at most 500 characters")
        public boolean isUserMessageShortEnough() {
            return !"user".equals(role) || content == null || content.length() <= 500;
        }
    }

    public record ChatRequest(
            @NotEmpty @Size(max = 20, message = "Too many messages") List<@Valid TurnRequest> messages,
            @Size(max = 12, message = "Too many conditions") List<@Size(max = 40) String> conditions) {
    }

    public record ConditionDto(String code, String label, String description) {
    }

    public record AppliedCondition(String code, String label) {
    }

    /** A suggested dish: the menu item's normal fields plus why it fits. */
    public record DishSuggestion(Long id, String name, String description, BigDecimal price, boolean vegetarian,
                                 String categorySlug, String categoryName, String emoji, String imageUrl,
                                 String details, List<String> tasteTags, List<String> reasons) {

        static DishSuggestion of(MenuItemDto m, List<String> reasons) {
            return new DishSuggestion(m.id(), m.name(), m.description(), m.price(), m.vegetarian(), m.categorySlug(),
                    m.categoryName(), m.emoji(), m.imageUrl(), m.details(), m.tasteTags(), reasons);
        }
    }

    public record ChatResponse(String reply, List<DishSuggestion> dishes, List<AppliedCondition> conditions,
                               boolean aiPowered, String disclaimer) {
    }
}
