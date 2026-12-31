package com.clothingstore.clothing_store_be;

import java.nio.file.Files;
import java.nio.file.Path;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.context.annotation.Import;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.web.servlet.MockMvc;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.content;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@SpringBootTest
@AutoConfigureMockMvc
@ActiveProfiles("test")
@Import(TestcontainersConfiguration.class)
class ClothingStoreBeApplicationTests {

	@Autowired
	private MockMvc mockMvc;

	@Test
	void contextLoads() {
	}

	@Test
	void demoGreetingEndpointIsRemoved() throws Exception {
		mockMvc.perform(get("/api/greeting"))
				.andExpect(status().isNotFound());
	}

	@Test
	void openApiDocumentDoesNotListGreetingAndResolvesConfiguredLimits() throws Exception {
		mockMvc.perform(get("/v3/api-docs"))
				.andExpect(status().isOk())
				.andExpect(jsonPath("$.paths['/api/greeting']").doesNotExist())
				.andExpect(jsonPath("$.paths['/api/v1/products'].get.parameters[?(@.name == 'page')].description")
						.value("Zero-based page index, 0..10000"))
				.andExpect(jsonPath("$.paths['/api/v1/products'].get.parameters[?(@.name == 'size')].description")
						.value("Page size, 1..50"));
	}

	@Test
	void openApiDocumentIsServed() throws Exception {
		mockMvc.perform(get("/v3/api-docs"))
				.andExpect(status().isOk())
				.andExpect(jsonPath("$.paths['/api/v1/products']").exists())
				.andExpect(jsonPath("$.paths['/api/v1/categories/{slug}']").exists());
	}

	@Test
	void catalogPhotosReferencedBySeedDataAreServedAsWebp() throws Exception {
		for (String path : new String[] {"products/men-classic-oxford-shirt-light-blue.webp",
				"products/women-floral-midi-dress.webp", "products/shoes-chelsea-boots.webp",
				"products/acc-classic-sunglasses-black.webp", "categories/men.webp", "categories/kids.webp",
				"promotions/new-season.webp"}) {
			mockMvc.perform(get("/images/" + path))
					.andExpect(status().isOk())
					.andExpect(content().contentTypeCompatibleWith("image/webp"));
		}
	}

	@Test
	void everyImageUrlInSeedScriptHasAMatchingStaticFile() throws Exception {
		String seed = Files.readString(Path.of("docker/mongo-init/seed.js"));
		Matcher m = Pattern.compile("'(/images/(?:categories|promotions)/[a-z-]+\\.webp)'").matcher(seed);
		int categoriesAndPromotions = 0;
		while (m.find()) {
			assertThat(Path.of("src/main/resources/static", m.group(1).substring(1))).exists();
			categoriesAndPromotions++;
		}
		assertThat(categoriesAndPromotions).isEqualTo(7);
		Matcher products = Pattern.compile("productImage\\(\\s*'([a-z0-9-]+)'").matcher(seed);
		int count = 0;
		while (products.find()) {
			assertThat(Path.of("src/main/resources/static/images/products", products.group(1) + ".webp")).exists();
			count++;
		}
		assertThat(count).isEqualTo(15);
	}

	@Test
	void colorTaggedProductPhotosReferencedBySeedScriptAreServedAsWebp() throws Exception {
		String seed = Files.readString(Path.of("docker/mongo-init/seed.js"));
		Matcher calls = Pattern.compile("colorImage\\('([a-z0-9-]+)', '([a-z0-9-]+)', text\\('([^']+)'").matcher(seed);
		int count = 0;
		while (calls.find()) {
			String file = calls.group(1) + "-" + calls.group(2) + ".webp";
			assertThat(calls.group(3)).containsIgnoringCase(calls.group(2).replace('-', ' '));
			mockMvc.perform(get("/images/products/" + file))
					.andExpect(status().isOk())
					.andExpect(content().contentTypeCompatibleWith("image/webp"));
			count++;
		}
		assertThat(count).isEqualTo(14);
	}

}
