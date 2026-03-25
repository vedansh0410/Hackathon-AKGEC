package com.finsight.config;

import com.finsight.model.Category;
import com.finsight.repository.CategoryRepository;
import org.springframework.boot.CommandLineRunner;
import org.springframework.context.annotation.*;
import org.springframework.web.client.RestTemplate;
import java.util.List;

@Configuration
public class AppConfig {

    @Bean
    public RestTemplate restTemplate() {
        return new RestTemplate();
    }

    @Bean
    public CommandLineRunner seedCategories(CategoryRepository categoryRepo) {
        return args -> {
            List<String> cats = List.of(
                "Food", "Travel", "Shopping", "Utilities",
                "Healthcare", "Entertainment", "Education", "Other"
            );
            for (String name : cats) {
                if (categoryRepo.findByName(name).isEmpty()) {
                    categoryRepo.save(Category.builder().name(name).build());
                }
            }
        };
    }
}
