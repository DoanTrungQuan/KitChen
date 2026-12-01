package vn.edu.restaurant.api;

import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.*;
import vn.edu.restaurant.api.dto.OrderDto;
import vn.edu.restaurant.api.dto.CreateOrderRequest;
import vn.edu.restaurant.api.dto.TableDto;
import vn.edu.restaurant.service.RestaurantService;
import java.util.List;

@RestController
@RequestMapping("/api/staff")
public class StaffController {
    private final RestaurantService restaurantService;
    public StaffController(RestaurantService restaurantService) { this.restaurantService = restaurantService; }

    @GetMapping("/orders")
    public List<OrderDto> getOrders() { return restaurantService.getStaffOrders(); }

    @GetMapping("/tables")
    public List<TableDto> getTables() { return restaurantService.getTables(); }

    @PostMapping("/orders")
    @ResponseStatus(HttpStatus.CREATED)
    public OrderDto createOrder(@RequestBody CreateOrderRequest request) { return restaurantService.createOrder(request); }

    @PostMapping("/orders/{id}/accept")
    public OrderDto acceptOrder(@PathVariable Long id) { return restaurantService.acceptOrder(id); }
}
