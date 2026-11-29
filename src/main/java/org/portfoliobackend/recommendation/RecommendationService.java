package org.portfoliobackend.recommendation;

import org.portfoliobackend.common.ApiException;
import org.portfoliobackend.recommendation.RecommendationDtos.AdminView;
import org.portfoliobackend.recommendation.RecommendationDtos.CreateRequest;
import org.portfoliobackend.recommendation.RecommendationDtos.CreateResponse;
import org.portfoliobackend.recommendation.RecommendationDtos.PublicView;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;

import java.util.List;
import java.util.UUID;
import java.util.regex.Pattern;

@Service
public class RecommendationService {

    /** A visitor can have at most this many recommendations waiting for approval. */
    static final int MAX_PENDING_PER_AUTHOR = 3;

    private static final Pattern UUID_PATTERN =
            Pattern.compile("^[0-9a-fA-F]{8}-[0-9a-fA-F]{4}-[0-9a-fA-F]{4}-[0-9a-fA-F]{4}-[0-9a-fA-F]{12}$");

    private final RecommendationRepository repository;

    public RecommendationService(RecommendationRepository repository) {
        this.repository = repository;
    }

    /** Approved recommendations for everyone, plus the caller's own pending ones. */
    public List<PublicView> listVisible(String authorId) {
        String id = isValidAuthorId(authorId) ? authorId : null;
        List<Recommendation> rows = id == null
                ? repository.findByStatusOrderByCreatedAtDesc(RecommendationStatus.APPROVED)
                : repository.findVisibleTo(id);
        return rows.stream().map(PublicView::of).toList();
    }

    public CreateResponse create(CreateRequest req, String authorIdHeader) {
        if (req.website() != null && !req.website().isBlank()) {
            // Honeypot filled in -> almost certainly a bot. Store nothing.
            throw new ApiException(HttpStatus.BAD_REQUEST, "Invalid submission");
        }

        // Reuse the visitor's id if they already have one, otherwise create a new one.
        String authorId = isValidAuthorId(authorIdHeader) ? authorIdHeader : UUID.randomUUID().toString();

        if (repository.countByAuthorIdAndStatus(authorId, RecommendationStatus.PENDING) >= MAX_PENDING_PER_AUTHOR) {
            throw new ApiException(HttpStatus.TOO_MANY_REQUESTS,
                    "You already have recommendations waiting for approval. Please wait until they are reviewed.");
        }

        String role = req.role() == null || req.role().isBlank() ? "Client" : req.role().trim();
        String logo = req.logo() == null || req.logo().isBlank() ? null : req.logo();

        Recommendation saved = repository.save(new Recommendation(
                req.name().trim(), req.email().trim(), role, req.text().trim(), req.rating(), logo,
                RecommendationStatus.PENDING, authorId));

        return new CreateResponse(authorId, PublicView.of(saved));
    }

    // ---------- admin ----------

    public List<AdminView> listForAdmin(RecommendationStatus status) {
        List<Recommendation> rows = status == null
                ? repository.findAllByOrderByCreatedAtDesc()
                : repository.findByStatusOrderByCreatedAtDesc(status);
        return rows.stream().map(AdminView::of).toList();
    }

    public AdminView approve(String id) {
        Recommendation r = find(id);
        r.approve();
        return AdminView.of(repository.save(r));
    }

    public AdminView reject(String id) {
        Recommendation r = find(id);
        r.reject();
        return AdminView.of(repository.save(r));
    }

    public void delete(String id) {
        repository.delete(find(id));
    }

    private Recommendation find(String id) {
        return repository.findById(id)
                .orElseThrow(() -> new ApiException(HttpStatus.NOT_FOUND, "Recommendation " + id + " not found"));
    }

    static boolean isValidAuthorId(String value) {
        return value != null && UUID_PATTERN.matcher(value).matches();
    }
}
