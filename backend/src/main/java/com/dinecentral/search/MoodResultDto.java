package com.dinecentral.search;

import com.dinecentral.menu.MenuItemDto;
import java.util.List;

/** One smart-search hit: the dish, how strong the match is, and WHY (the matched taste tags). */
public record MoodResultDto(MenuItemDto item, double score, List<String> matchedTags) {
}
