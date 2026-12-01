package vn.edu.restaurant.api;

import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.*;
import vn.edu.restaurant.api.dto.CreateOrderRequest;
import vn.edu.restaurant.api.dto.OrderDto;
import vn.edu.restaurant.service.RestaurantService;

@RestController
@RequestMapping("/api/orders")
public class OrderController {
    private final RestaurantService restaurantService;
    public OrderController(RestaurantService restaurantService) { this.restaurantService = restaurantService; }

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    public OrderDto createOrder(@RequestBody CreateOrderRequest request) { return restaurantService.createOrder(request); }

    @GetMapping("/tracking/{trackingCode}")
    public OrderDto getOrderByTrackingCode(@PathVariable String trackingCode) {
        return restaurantService.getOrderByTrackingCode(trackingCode);
    }
}
