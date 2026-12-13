package sk.ukf.pizzeria.config;

import org.springframework.context.annotation.Configuration;
import org.springframework.web.servlet.config.annotation.ResourceHandlerRegistry;
import org.springframework.web.servlet.config.annotation.WebMvcConfigurer;
import sk.ukf.pizzeria.service.PizzaImageService;

@Configuration
public class UploadConfig implements WebMvcConfigurer {

    private final PizzaImageService pizzaImageService;

    public UploadConfig(PizzaImageService pizzaImageService) {
        this.pizzaImageService = pizzaImageService;
    }

    @Override
    public void addResourceHandlers(
            ResourceHandlerRegistry registry
    ) {

        String location = pizzaImageService.getDirectory()
                .toUri()
                .toString();

        if (!location.endsWith("/")) {
            location += "/";
        }

        registry.addResourceHandler("/uploads/pizzas/**")
                .addResourceLocations(location);
    }
}