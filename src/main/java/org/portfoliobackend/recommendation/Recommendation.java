package org.portfoliobackend.recommendation;

import org.springframework.data.annotation.Id;
import org.springframework.data.mongodb.core.index.CompoundIndex;
import org.springframework.data.mongodb.core.index.Indexed;
import org.springframework.data.mongodb.core.mapping.Document;

import java.time.Instant;

/** Stored in the MongoDB collection "recommendations". */
@Document(collection = "recommendations")
@CompoundIndex(name = "author_status", def = "{'authorId': 1, 'status': 1}")
public class Recommendation {

    @Id
    private String id;

    private String name;

    /** Private: stored so you can contact the person, never returned by the public API. */
    private String email;

    private String role;

    private String text;

    /** Star rating 1-5 given by the person (null for older entries). */
    private Integer rating;

    /** Optional image as a data URL (data:image/png;base64,...). */
    private String logo;

    @Indexed
    private RecommendationStatus status = RecommendationStatus.PENDING;

    /** Anonymous id handed to the visitor so they can see their own pending recommendations. */
    private String authorId;

    private Instant createdAt = Instant.now();

    private Instant approvedAt;

    protected Recommendation() {
    }

    public Recommendation(String name, String email, String role, String text, Integer rating, String logo,
                          RecommendationStatus status, String authorId) {
        this.name = name;
        this.email = email;
        this.role = role;
        this.text = text;
        this.rating = rating;
        this.logo = logo;
        this.status = status;
        this.authorId = authorId;
        if (status == RecommendationStatus.APPROVED) {
            this.approvedAt = createdAt;
        }
    }

    public void approve() {
        this.status = RecommendationStatus.APPROVED;
        this.approvedAt = Instant.now();
    }

    public void reject() {
        this.status = RecommendationStatus.REJECTED;
        this.approvedAt = null;
    }

    public String getId() { return id; }
    public String getName() { return name; }
    public String getEmail() { return email; }
    public String getRole() { return role; }
    public String getText() { return text; }
    public Integer getRating() { return rating; }
    public String getLogo() { return logo; }
    public RecommendationStatus getStatus() { return status; }
    public String getAuthorId() { return authorId; }
    public Instant getCreatedAt() { return createdAt; }
    public Instant getApprovedAt() { return approvedAt; }
}
