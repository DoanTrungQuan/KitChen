package vn.edu.restaurant.api;

import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;
import vn.edu.restaurant.api.dto.MenuCategoryDto;
import vn.edu.restaurant.service.RestaurantService;
import java.util.List;

@RestController
@RequestMapping("/api/menu")
public class MenuController {
    private final RestaurantService restaurantService;
    public MenuController(RestaurantService restaurantService) { this.restaurantService = restaurantService; }

    @GetMapping
    public List<MenuCategoryDto> getMenu() { return restaurantService.getMenu(); }
}
