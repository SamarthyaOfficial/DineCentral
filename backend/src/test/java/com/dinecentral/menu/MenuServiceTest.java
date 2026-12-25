package com.dinecentral.menu;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import com.dinecentral.common.NotFoundException;
import java.util.List;
import java.util.Optional;
import org.junit.jupiter.api.Test;

/** Unit test: the service's own rules, with the repositories faked. */
class MenuServiceTest {

    private final CategoryRepository categories = mock(CategoryRepository.class);
    private final MenuItemRepository items = mock(MenuItemRepository.class);
    private final MenuService service = new MenuService(categories, items);

    @Test
    void nullFiltersBecomeEmptyStringsAndQueryIsTrimmed() {
        when(items.search("", "", "")).thenReturn(List.of());
        when(items.search("pizza", "chicken", "veg")).thenReturn(List.of());

        service.searchItems(null, null, null);
        service.searchItems(" pizza ", "  chicken ", " VEG ");

        verify(items).search("", "", "");
        verify(items).search("pizza", "chicken", "veg");
    }

    @Test
    void missingItemThrowsNotFound() {
        when(items.findByIdWithCategory(99L)).thenReturn(Optional.empty());

        assertThatThrownBy(() -> service.getItem(99L))
                .isInstanceOf(NotFoundException.class)
                .hasMessageContaining("99");
    }

    @Test
    void emptyResultIsAnEmptyListNotAnError() {
        when(items.search("", "zzz", "")).thenReturn(List.of());
        assertThat(service.searchItems(null, "zzz", null)).isEmpty();
    }

    @Test
    void unknownDietValueIsABadRequest() {
        assertThatThrownBy(() -> service.searchItems(null, null, "vegan-ish"))
                .isInstanceOf(com.dinecentral.common.BadRequestException.class);
    }
}
