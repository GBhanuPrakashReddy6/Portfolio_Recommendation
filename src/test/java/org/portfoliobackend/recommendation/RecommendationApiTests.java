package org.portfoliobackend.recommendation;

import com.jayway.jsonpath.JsonPath;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.junit.jupiter.api.condition.EnabledIf;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;

import static org.hamcrest.Matchers.*;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

@SpringBootTest
@EnabledIf("org.portfoliobackend.MongoConfigured#configured")
@AutoConfigureMockMvc
class RecommendationApiTests {

    private static final String ADMIN = "test-admin-key";

    @Autowired
    MockMvc mvc;

    @Autowired
    RecommendationRepository repository;

    @BeforeEach
    void clean() {
        repository.deleteAll();
    }

    private String body(String name, String text) {
        return """
                {"name":"%s","email":"a@b.com","text":"%s"}
                """.formatted(name, text);
    }

    private String submit(String authorId, String name) throws Exception {
        var req = post("/api/recommendations").contentType(MediaType.APPLICATION_JSON)
                .content(body(name, "Really great to work with, highly recommended."));
        if (authorId != null) {
            req.header("X-Author-Id", authorId);
        }
        String json = mvc.perform(req)
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.authorId").isString())
                .andExpect(jsonPath("$.recommendation.pending").value(true))
                .andExpect(jsonPath("$.recommendation.role").value("Client"))
                .andExpect(jsonPath("$.recommendation.email").doesNotExist())
                .andReturn().getResponse().getContentAsString();
        return json;
    }

    @Test
    void pendingIsVisibleOnlyToAuthorUntilApproved() throws Exception {
        String json = submit(null, "Alice");
        String authorId = JsonPath.read(json, "$.authorId");
        String id = JsonPath.read(json, "$.recommendation.id");

        // Other visitors don't see it
        mvc.perform(get("/api/recommendations"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$", hasSize(0)));
        mvc.perform(get("/api/recommendations").header("X-Author-Id", "00000000-0000-0000-0000-000000000000"))
                .andExpect(jsonPath("$", hasSize(0)));

        // The author sees it, marked pending
        mvc.perform(get("/api/recommendations").header("X-Author-Id", authorId))
                .andExpect(jsonPath("$", hasSize(1)))
                .andExpect(jsonPath("$[0].name").value("Alice"))
                .andExpect(jsonPath("$[0].pending").value(true));

        // Admin approves
        mvc.perform(put("/api/admin/recommendations/{id}/approve", id).header("X-Admin-Key", ADMIN))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.status").value("APPROVED"));

        // Now everyone sees it
        mvc.perform(get("/api/recommendations"))
                .andExpect(jsonPath("$", hasSize(1)))
                .andExpect(jsonPath("$[0].pending").value(false));
    }

    @Test
    void sameAuthorIdIsReused() throws Exception {
        String first = JsonPath.read(submit(null, "Bob"), "$.authorId");
        String second = JsonPath.read(submit(first, "Bob"), "$.authorId");
        org.assertj.core.api.Assertions.assertThat(second).isEqualTo(first);
    }

    @Test
    void limitsPendingPerAuthor() throws Exception {
        String authorId = JsonPath.read(submit(null, "Carl"), "$.authorId");
        submit(authorId, "Carl");
        submit(authorId, "Carl");
        mvc.perform(post("/api/recommendations").header("X-Author-Id", authorId)
                        .contentType(MediaType.APPLICATION_JSON).content(body("Carl", "One more recommendation text")))
                .andExpect(status().isTooManyRequests());
    }

    @Test
    void rejectedIsHiddenFromAuthorToo() throws Exception {
        String json = submit(null, "Dana");
        String authorId = JsonPath.read(json, "$.authorId");
        String id = JsonPath.read(json, "$.recommendation.id");
        mvc.perform(put("/api/admin/recommendations/{id}/reject", id).header("X-Admin-Key", ADMIN))
                .andExpect(status().isOk());
        mvc.perform(get("/api/recommendations").header("X-Author-Id", authorId))
                .andExpect(jsonPath("$", hasSize(0)));
    }

    @Test
    void validatesInput() throws Exception {
        mvc.perform(post("/api/recommendations").contentType(MediaType.APPLICATION_JSON)
                        .content("{\"name\":\"\",\"email\":\"nope\",\"text\":\"short\",\"logo\":\"http://x/y.png\"}"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.errors.name").exists())
                .andExpect(jsonPath("$.errors.email").exists())
                .andExpect(jsonPath("$.errors.text").exists())
                .andExpect(jsonPath("$.errors.logo").exists());
    }

    @Test
    void acceptsOptionalLogo() throws Exception {
        mvc.perform(post("/api/recommendations").contentType(MediaType.APPLICATION_JSON)
                        .content("{\"name\":\"Eve\",\"email\":\"e@x.com\",\"text\":\"Lovely work, thank you!\",\"logo\":\"data:image/png;base64,iVBORw0KGgo=\"}"))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.recommendation.logo", startsWith("data:image/png")));
    }

    @Test
    void savesStarRatingAndRejectsOutOfRange() throws Exception {
        mvc.perform(post("/api/recommendations").contentType(MediaType.APPLICATION_JSON)
                        .content("{\"name\":\"Finn\",\"email\":\"f@x.com\",\"text\":\"Five stars, great backend work!\",\"rating\":5}"))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.recommendation.rating").value(5));

        for (int bad : new int[] {0, 6}) {
            mvc.perform(post("/api/recommendations").contentType(MediaType.APPLICATION_JSON)
                            .content("{\"name\":\"Gus\",\"email\":\"g@x.com\",\"text\":\"Some recommendation text\",\"rating\":" + bad + "}"))
                    .andExpect(status().isBadRequest())
                    .andExpect(jsonPath("$.errors.rating").exists());
        }
    }

    @Test
    void adminNeedsKey() throws Exception {
        mvc.perform(get("/api/admin/recommendations")).andExpect(status().isUnauthorized());
        mvc.perform(get("/api/admin/recommendations").header("X-Admin-Key", "wrong")).andExpect(status().isUnauthorized());
        mvc.perform(get("/api/admin/recommendations").header("X-Admin-Key", ADMIN)).andExpect(status().isOk());
    }
}
