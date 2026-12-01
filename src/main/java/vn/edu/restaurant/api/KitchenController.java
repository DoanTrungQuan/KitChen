package vn.edu.restaurant.api;

import org.springframework.web.bind.annotation.*;
import vn.edu.restaurant.api.dto.OrderDto;
import vn.edu.restaurant.api.dto.UpdateDishStatusRequest;
import vn.edu.restaurant.service.RestaurantService;
import java.util.List;

@RestController
@RequestMapping("/api/kitchen/orders")
public class KitchenController {
    private final RestaurantService restaurantService;
    public KitchenController(RestaurantService restaurantService) { this.restaurantService = restaurantService; }

    @GetMapping
    public List<OrderDto> getOrders() { return restaurantService.getKitchenOrders(); }

    @PatchMapping("/{orderId}/items/{itemId}/status")
    public OrderDto updateDishStatus(@PathVariable Long orderId, @PathVariable Long itemId,
                                     @RequestBody UpdateDishStatusRequest request) {
        return restaurantService.updateDishStatus(orderId, itemId, request == null ? null : request.status());
    }
}
