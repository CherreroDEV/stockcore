package core;

import com.fasterxml.jackson.databind.ObjectMapper;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.request.MockHttpServletRequestBuilder;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

@SpringBootTest
@AutoConfigureMockMvc
class InventoryTest {
    @Autowired MockMvc api;
    @Autowired ObjectMapper mapper;

    private String request(MockHttpServletRequestBuilder request, String body, int expected) throws Exception {
        return api.perform(request.contentType("application/json").content(body))
            .andExpect(status().is(expected)).andReturn().getResponse().getContentAsString();
    }

    private String login() throws Exception {
        String body = request(post("/api/auth/login"),
            """
            {"username":"ana","password":"StockDemo21!"}
            """, 200);
        return "Bearer " + mapper.readTree(body).get("token").asText();
    }

    @Test
    void authentication() throws Exception {
        String credentials = """
            {"username":"test_user","password":"password123"}
            """;
        request(post("/api/auth/register"), credentials, 201);
        request(post("/api/auth/register"), credentials, 409);
        request(post("/api/auth/login"), credentials, 200);
        request(post("/api/auth/login"), credentials.replace("123", "456"), 401);
        api.perform(get("/api/products")).andExpect(status().isUnauthorized())
            .andExpect(jsonPath("$.code").value(401));
        api.perform(get("/api/categories").header("Authorization", "Bearer invalid"))
            .andExpect(status().isUnauthorized()).andExpect(jsonPath("$.timestamp").exists());
    }

    @Test
    void inventory() throws Exception {
        String auth = login();
        String category = request(post("/api/categories").header("Authorization", auth),
            """
            {"name":"Prueba"}
            """, 201);
        long id = mapper.readTree(category).get("id").asLong();
        String path = "/api/categories/" + id;
        request(put(path).header("Authorization", auth), "{\"name\":\"Nueva\"}", 200);
        request(get(path).header("Authorization", auth), "", 200);
        request(get("/api/categories").header("Authorization", auth), "", 200);
        String input = """
            {"name":"Mesa","price":23.50,"stock":4,"categoryId":%d}
            """.formatted(id);
        String product = request(post("/api/products").header("Authorization", auth), input, 201);
        String item = "/api/products/" + mapper.readTree(product).get("id").asLong();
        request(put(item).header("Authorization", auth), input.replace("Mesa", "Silla"), 200);
        request(delete(path).header("Authorization", auth), "", 409);
        request(patch(item + "/stock").header("Authorization", auth), "{\"delta\":3}", 200);
        request(patch(item + "/stock").header("Authorization", auth), "{\"delta\":-2}", 200);
        request(patch(item + "/stock").header("Authorization", auth), "{\"delta\":-6}", 409);
        api.perform(get(item).header("Authorization", auth)).andExpect(status().isOk())
            .andExpect(jsonPath("$.stock").value(5)).andExpect(jsonPath("$.name").value("Silla"));
        api.perform(get("/api/products").header("Authorization", auth)
            .param("categoryId", "1").param("minPrice", "10").param("maxPrice", "20")
            .param("size", "1").param("page", "1").param("sort", "price,desc"))
            .andExpect(status().isOk()).andExpect(jsonPath("$.page.totalElements").value(3))
            .andExpect(jsonPath("$.content[0].price").value(15));
        api.perform(post("/api/products").header("Authorization", auth)
            .contentType("application/json").content("{}"))
            .andExpect(status().isBadRequest()).andExpect(jsonPath("$.errors.stock").exists());
        api.perform(get("/api/products").header("Authorization", auth).param("size", "0"))
            .andExpect(status().isBadRequest()).andExpect(jsonPath("$.errors.size").exists());
        request(delete(item).header("Authorization", auth), "", 204);
        request(get(item).header("Authorization", auth), "", 404);
        request(delete(path).header("Authorization", auth), "", 204);
    }

    @Test
    void swagger() throws Exception {
        api.perform(get("/swagger-ui.html")).andExpect(status().is3xxRedirection());
        api.perform(get("/v3/api-docs")).andExpect(status().isOk())
            .andExpect(jsonPath("$.components.securitySchemes.bearer.scheme").value("bearer"))
            .andExpect(jsonPath("$.paths['/api/products'].get.security[0].bearer").exists());
    }
}
