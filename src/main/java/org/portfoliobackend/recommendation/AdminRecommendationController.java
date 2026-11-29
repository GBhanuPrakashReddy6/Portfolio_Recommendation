package org.portfoliobackend.recommendation;

import org.portfoliobackend.recommendation.RecommendationDtos.AdminView;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.*;

import java.util.List;

/**
 * Admin endpoints, protected by {@link org.portfoliobackend.config.AdminKeyInterceptor}
 * (header {@code X-Admin-Key} must match the {@code ADMIN_KEY} environment variable).
 */
@RestController
@RequestMapping("/api/admin/recommendations")
public class AdminRecommendationController {

    private final RecommendationService service;

    public AdminRecommendationController(RecommendationService service) {
        this.service = service;
    }

    /** ?status=PENDING | APPROVED | REJECTED, or nothing for all. */
    @GetMapping
    public List<AdminView> list(@RequestParam(required = false) RecommendationStatus status) {
        return service.listForAdmin(status);
    }

    @PutMapping("/{id}/approve")
    public AdminView approve(@PathVariable String id) {
        return service.approve(id);
    }

    @PutMapping("/{id}/reject")
    public AdminView reject(@PathVariable String id) {
        return service.reject(id);
    }

    @DeleteMapping("/{id}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void delete(@PathVariable String id) {
        service.delete(id);
    }
}
