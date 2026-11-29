package org.portfoliobackend.recommendation;

import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;

import java.time.Instant;

public final class RecommendationDtos {

    private RecommendationDtos() {
    }

    /** Body of POST /api/recommendations. */
    public record CreateRequest(
            @NotBlank @Size(max = 80) String name,
            @NotBlank @Email @Size(max = 120) String email,
            @Size(max = 80) String role,
            @NotBlank @Size(min = 10, max = 1000) String text,
            // Optional star rating 1-5 (the website form always sends one).
            @Min(value = 1, message = "rating must be between 1 and 5")
            @Max(value = 5, message = "rating must be between 1 and 5")
            Integer rating,
            // Optional: a data URL of an image, max ~500 KB of image data.
            @Size(max = 700_000, message = "logo must be smaller than 500 KB")
            @Pattern(regexp = "^data:image/(png|jpe?g|gif|webp|svg\\+xml);base64,[A-Za-z0-9+/=]+$",
                    message = "logo must be a PNG, JPG, GIF, WEBP or SVG image")
            String logo,
            // Honeypot: real visitors never see/fill this field.
            String website
    ) {
    }

    /** Public view: no email, no authorId. */
    public record PublicView(
            String id,
            String name,
            String role,
            String text,
            Integer rating,
            String logo,
            boolean pending,
            Instant createdAt
    ) {
        static PublicView of(Recommendation r) {
            return new PublicView(r.getId(), r.getName(), r.getRole(), r.getText(), r.getRating(), r.getLogo(),
                    r.getStatus() == RecommendationStatus.PENDING, r.getCreatedAt());
        }
    }

    /** Returned after a submission: the saved item plus the visitor's author id to keep. */
    public record CreateResponse(String authorId, PublicView recommendation) {
    }

    /** Admin view: everything. */
    public record AdminView(
            String id,
            String name,
            String email,
            String role,
            String text,
            Integer rating,
            boolean hasLogo,
            RecommendationStatus status,
            String authorId,
            Instant createdAt,
            Instant approvedAt
    ) {
        static AdminView of(Recommendation r) {
            return new AdminView(r.getId(), r.getName(), r.getEmail(), r.getRole(), r.getText(), r.getRating(),
                    r.getLogo() != null, r.getStatus(), r.getAuthorId(), r.getCreatedAt(), r.getApprovedAt());
        }
    }
}
