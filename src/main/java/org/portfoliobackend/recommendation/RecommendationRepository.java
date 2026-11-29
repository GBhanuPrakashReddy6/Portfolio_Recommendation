package org.portfoliobackend.recommendation;

import org.springframework.data.mongodb.repository.MongoRepository;
import org.springframework.data.mongodb.repository.Query;

import java.util.List;

public interface RecommendationRepository extends MongoRepository<Recommendation, String> {

    /** Everything approved, plus this visitor's own pending ones (newest first). */
    @Query(value = "{ '$or': [ { 'status': 'APPROVED' }, { 'authorId': ?0, 'status': 'PENDING' } ] }",
            sort = "{ 'createdAt': -1 }")
    List<Recommendation> findVisibleTo(String authorId);

    List<Recommendation> findByStatusOrderByCreatedAtDesc(RecommendationStatus status);

    List<Recommendation> findAllByOrderByCreatedAtDesc();

    long countByAuthorIdAndStatus(String authorId, RecommendationStatus status);
}
