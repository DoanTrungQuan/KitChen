package vn.edu.restaurant.api;

import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.web.bind.annotation.*;
import vn.edu.restaurant.api.dto.*;
import vn.edu.restaurant.domain.PaymentMethod;
import vn.edu.restaurant.service.RestaurantService;
import java.time.LocalDate;
import java.util.List;

@RestController
@RequestMapping("/api/management")
public class ManagementController {
    private final RestaurantService restaurantService;

    public ManagementController(RestaurantService restaurantService) { this.restaurantService = restaurantService; }

    @GetMapping("/menu")
    public List<MenuCategoryDto> getMenu() { return restaurantService.getManagementMenu(); }

    @PostMapping("/menu/items")
    public MenuItemDto createMenuItem(@RequestBody MenuItemRequest request) { return restaurantService.createMenuItem(request); }

    @PutMapping("/menu/items/{id}")
    public MenuItemDto updateMenuItem(@PathVariable Long id, @RequestBody MenuItemRequest request) {
        return restaurantService.updateMenuItem(id, request);
    }

    @DeleteMapping("/menu/items/{id}")
    public void deleteMenuItem(@PathVariable Long id) { restaurantService.deleteMenuItem(id); }

    @GetMapping("/orders")
    public List<OrderDto> getOrders() { return restaurantService.getOpenOrders(); }

    @GetMapping("/orders/{id}/invoice")
    public InvoiceDto getInvoice(@PathVariable Long id) { return restaurantService.getInvoice(id); }

    @PostMapping("/orders/{id}/payment")
    public InvoiceDto payOrder(@PathVariable Long id, @RequestBody PaymentRequest request) {
        return restaurantService.payOrder(id, request == null ? null : request.method());
    }

    @GetMapping("/revenue")
    public RevenueReportDto getRevenue(
            @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate from,
            @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate to) {
        return restaurantService.getRevenue(from, to);
    }
}
