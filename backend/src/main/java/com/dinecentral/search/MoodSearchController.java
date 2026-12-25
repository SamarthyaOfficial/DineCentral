package com.dinecentral.search;

import java.util.List;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

/** Public smart-search endpoint: GET /api/search/mood?q=something spicy&diet=veg&limit=8 */
@RestController
@RequestMapping("/api/search")
public class MoodSearchController {

    private final MoodSearchService service;

    public MoodSearchController(MoodSearchService service) {
        this.service = service;
    }

    @GetMapping("/mood")
    public List<MoodResultDto> mood(
            @RequestParam(required = false) String q,
            @RequestParam(required = false) String diet,
            @RequestParam(required = false) Integer limit) {
        return service.search(q, diet, limit);
    }
}
