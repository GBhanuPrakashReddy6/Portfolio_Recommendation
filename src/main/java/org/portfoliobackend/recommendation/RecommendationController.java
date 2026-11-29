package org.portfoliobackend.recommendation;

import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.portfoliobackend.recommendation.RecommendationDtos.CreateRequest;
import org.portfoliobackend.recommendation.RecommendationDtos.CreateResponse;
import org.portfoliobackend.recommendation.RecommendationDtos.PublicView;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.*;

import java.util.List;

/**
 * Public endpoints.
 * <p>
 * The visitor's anonymous id travels in the {@code X-Author-Id} header. The first POST creates it
 * and returns it in the response; the frontend keeps it in localStorage and sends it on every
 * later request, so that visitor sees their own pending recommendations.
 */
@RestController
@RequiredArgsConstructor
@RequestMapping("/api/recommendations")
public class RecommendationController {

    public static final String AUTHOR_HEADER = "X-Author-Id";

    private final RecommendationService service;

    @GetMapping
    public List<PublicView> list(@RequestHeader(value = AUTHOR_HEADER, required = false) String authorId) {
        return service.listVisible(authorId);
    }

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    public CreateResponse create(@Valid @RequestBody CreateRequest request,
                                 @RequestHeader(value = AUTHOR_HEADER, required = false) String authorId) {
        return service.create(request, authorId);
    }
}
