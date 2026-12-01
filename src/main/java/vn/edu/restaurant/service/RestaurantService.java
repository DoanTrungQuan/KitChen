package vn.edu.restaurant.service;

import jakarta.persistence.EntityNotFoundException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import vn.edu.restaurant.api.dto.*;
import vn.edu.restaurant.domain.*;
import vn.edu.restaurant.repository.CustomerOrderRepository;
import vn.edu.restaurant.repository.MenuCategoryRepository;
import vn.edu.restaurant.repository.MenuItemRepository;
import java.math.BigDecimal;
import java.security.SecureRandom;
import java.time.Instant;
import java.time.LocalDate;
import java.time.ZoneId;
import java.util.*;
import java.util.stream.Collectors;

@Service
public class RestaurantService {
    private static final SecureRandom RANDOM = new SecureRandom();
    private static final String TRACKING_CHARS = "ABCDEFGHJKLMNPQRSTUVWXYZ23456789";
    private static final ZoneId RESTAURANT_ZONE = ZoneId.of("Asia/Ho_Chi_Minh");
    private final MenuCategoryRepository categoryRepository;
    private final MenuItemRepository menuItemRepository;
    private final CustomerOrderRepository orderRepository;

    public RestaurantService(MenuCategoryRepository categoryRepository, MenuItemRepository menuItemRepository,
                             CustomerOrderRepository orderRepository) {
        this.categoryRepository = categoryRepository;
        this.menuItemRepository = menuItemRepository;
        this.orderRepository = orderRepository;
    }

    @Transactional(readOnly = true)
    public List<MenuCategoryDto> getMenu() {
        List<MenuItem> availableItems = menuItemRepository.findByAvailableTrueOrderByNameAsc();
        Map<Long, List<MenuItemDto>> itemsByCategory = availableItems.stream().collect(Collectors.groupingBy(
                item -> item.getCategory().getId(), LinkedHashMap::new,
                Collectors.mapping(this::toMenuItemDto, Collectors.toList())));
        return categoryRepository.findAllByOrderBySortOrderAscNameAsc().stream()
                .map(category -> new MenuCategoryDto(category.getId(), category.getName(), category.getDescription(),
                        itemsByCategory.getOrDefault(category.getId(), List.of())))
                .filter(category -> !category.items().isEmpty())
                .toList();
    }

    @Transactional(readOnly = true)
    public List<MenuCategoryDto> getManagementMenu() {
        Map<Long, List<MenuItemDto>> itemsByCategory = menuItemRepository.findAllByOrderByNameAsc().stream()
                .collect(Collectors.groupingBy(item -> item.getCategory().getId(), LinkedHashMap::new,
                        Collectors.mapping(this::toMenuItemDto, Collectors.toList())));
        return categoryRepository.findAllByOrderBySortOrderAscNameAsc().stream()
                .map(category -> new MenuCategoryDto(category.getId(), category.getName(), category.getDescription(),
                        itemsByCategory.getOrDefault(category.getId(), List.of())))
                .toList();
    }

    @Transactional
    public MenuItemDto createMenuItem(MenuItemRequest request) {
        MenuItemValues values = validateMenuItem(request);
        MenuCategory category = categoryRepository.findById(values.categoryId())
                .orElseThrow(() -> new IllegalArgumentException("Danh mục không tồn tại."));
        return toMenuItemDto(menuItemRepository.save(new MenuItem(values.name(), values.description(), values.price(), values.imageUrl(), category)));
    }

    @Transactional
    public MenuItemDto updateMenuItem(Long id, MenuItemRequest request) {
        MenuItemValues values = validateMenuItem(request);
        MenuItem item = menuItemRepository.findById(id)
                .orElseThrow(() -> new EntityNotFoundException("Không tìm thấy món ăn."));
        MenuCategory category = categoryRepository.findById(values.categoryId())
                .orElseThrow(() -> new IllegalArgumentException("Danh mục không tồn tại."));
        item.update(values.name(), values.description(), values.price(), values.imageUrl(), category);
        item.setAvailable(true);
        return toMenuItemDto(menuItemRepository.save(item));
    }

    @Transactional
    public void deleteMenuItem(Long id) {
        MenuItem item = menuItemRepository.findById(id)
                .orElseThrow(() -> new EntityNotFoundException("Không tìm thấy món ăn."));
        item.setAvailable(false);
        menuItemRepository.save(item);
    }

    @Transactional
    public OrderDto createOrder(CreateOrderRequest request) {
        if (request == null || request.tableNumber() == null || request.tableNumber() < 1 || request.tableNumber() > 200) {
            throw new IllegalArgumentException("Số bàn phải từ 1 đến 200.");
        }
        if (request.items() == null || request.items().isEmpty() || request.items().size() > 25) {
            throw new IllegalArgumentException("Đơn hàng cần có từ 1 đến 25 món.");
        }

        Map<Long, Integer> quantities = new LinkedHashMap<>();
        for (OrderItemRequest line : request.items()) {
            if (line == null || line.menuItemId() == null || line.quantity() == null || line.quantity() < 1 || line.quantity() > 20) {
                throw new IllegalArgumentException("Số lượng mỗi món phải từ 1 đến 20.");
            }
            quantities.merge(line.menuItemId(), line.quantity(), Integer::sum);
        }
        if (quantities.values().stream().anyMatch(quantity -> quantity > 20)) {
            throw new IllegalArgumentException("Tổng số lượng mỗi món không được vượt quá 20.");
        }

        CustomerOrder order = new CustomerOrder(newTrackingCode(), request.tableNumber(), cleanCustomerName(request.customerName()));
        BigDecimal total = BigDecimal.ZERO;
        for (Map.Entry<Long, Integer> line : quantities.entrySet()) {
            MenuItem menuItem = menuItemRepository.findById(line.getKey())
                    .filter(MenuItem::isAvailable)
                    .orElseThrow(() -> new IllegalArgumentException("Có món không còn phục vụ trong thực đơn."));
            OrderItem orderItem = new OrderItem(menuItem, line.getValue());
            order.addItem(orderItem);
            total = total.add(menuItem.getPrice().multiply(BigDecimal.valueOf(line.getValue())));
        }
        order.setTotalAmount(total);
        return toOrderDto(orderRepository.save(order));
    }

    @Transactional(readOnly = true)
    public List<TableDto> getTables() {
        Map<Integer, List<CustomerOrder>> ordersByTable = orderRepository.findAllByOrderByCreatedAtDesc().stream()
                .filter(order -> order.getStatus() != OrderStatus.COMPLETED && order.getStatus() != OrderStatus.CANCELLED)
                .collect(Collectors.groupingBy(CustomerOrder::getTableNumber));
        List<TableDto> tables = new ArrayList<>();
        for (int table = 1; table <= 20; table++) {
            List<CustomerOrder> orders = ordersByTable.getOrDefault(table, List.of());
            String status = orders.isEmpty() ? "FREE" : orders.stream().anyMatch(order -> order.getStatus() == OrderStatus.READY)
                    ? "WAITING_PAYMENT" : "OCCUPIED";
            tables.add(new TableDto(table, status, orders.stream().map(this::toOrderDto).toList()));
        }
        return tables;
    }

    @Transactional(readOnly = true)
    public OrderDto getOrderById(Long id) {
        return toOrderDto(orderRepository.findDetailedById(id).orElseThrow(() -> new EntityNotFoundException("Không tìm thấy đơn hàng.")));
    }

    @Transactional(readOnly = true)
    public OrderDto getOrderByTrackingCode(String code) {
        String normalized = code == null ? "" : code.trim().toUpperCase(Locale.ROOT);
        return toOrderDto(orderRepository.findByTrackingCode(normalized)
                .orElseThrow(() -> new EntityNotFoundException("Không tìm thấy đơn hàng theo mã này.")));
    }

    @Transactional(readOnly = true)
    public List<OrderDto> getStaffOrders() {
        return orderRepository.findAllByOrderByCreatedAtDesc().stream()
                .filter(order -> order.getStatus() != OrderStatus.COMPLETED && order.getStatus() != OrderStatus.CANCELLED)
                .map(this::toOrderDto).toList();
    }

    @Transactional
    public OrderDto acceptOrder(Long id) {
        CustomerOrder order = orderRepository.findDetailedById(id)
                .orElseThrow(() -> new EntityNotFoundException("Không tìm thấy đơn hàng."));
        if (order.getStatus() != OrderStatus.PLACED) {
            throw new IllegalArgumentException("Chỉ có thể tiếp nhận đơn đang chờ xác nhận.");
        }
        order.setStatus(OrderStatus.ACCEPTED);
        return toOrderDto(orderRepository.save(order));
    }

    @Transactional(readOnly = true)
    public List<OrderDto> getKitchenOrders() {
        return orderRepository.findAllByStatusInOrderByCreatedAtAsc(List.of(OrderStatus.ACCEPTED, OrderStatus.PREPARING)).stream()
                .filter(order -> order.getItems().stream().anyMatch(item -> item.getStatus() != DishStatus.READY && item.getStatus() != DishStatus.SERVED))
                .map(this::toOrderDto).toList();
    }

    @Transactional
    public OrderDto updateDishStatus(Long orderId, Long itemId, DishStatus newStatus) {
        if (newStatus != DishStatus.PREPARING && newStatus != DishStatus.READY) {
            throw new IllegalArgumentException("Trạng thái món chỉ có thể là PREPARING hoặc READY.");
        }
        CustomerOrder order = orderRepository.findDetailedById(orderId)
                .orElseThrow(() -> new EntityNotFoundException("Không tìm thấy đơn hàng."));
        if (order.getStatus() != OrderStatus.ACCEPTED && order.getStatus() != OrderStatus.PREPARING) {
            throw new IllegalArgumentException("Đơn hàng chưa được nhân viên tiếp nhận hoặc đã hoàn tất.");
        }
        OrderItem item = order.getItems().stream().filter(candidate -> candidate.getId().equals(itemId)).findFirst()
                .orElseThrow(() -> new EntityNotFoundException("Không tìm thấy món trong đơn hàng."));
        if (item.getStatus() == DishStatus.READY && newStatus == DishStatus.PREPARING) {
            throw new IllegalArgumentException("Món đã hoàn thành không thể chuyển lại trạng thái đang chế biến.");
        }
        item.setStatus(newStatus);
        boolean allReady = order.getItems().stream().allMatch(dish -> dish.getStatus() == DishStatus.READY || dish.getStatus() == DishStatus.SERVED);
        boolean anyStarted = order.getItems().stream().anyMatch(dish -> dish.getStatus() == DishStatus.PREPARING || dish.getStatus() == DishStatus.READY || dish.getStatus() == DishStatus.SERVED);
        if (allReady) order.setStatus(OrderStatus.READY);
        else if (anyStarted) order.setStatus(OrderStatus.PREPARING);
        return toOrderDto(orderRepository.save(order));
    }

    @Transactional(readOnly = true)
    public List<OrderDto> getOpenOrders() { return getStaffOrders(); }

    @Transactional(readOnly = true)
    public InvoiceDto getInvoice(Long orderId) {
        CustomerOrder order = orderRepository.findDetailedById(orderId)
                .orElseThrow(() -> new EntityNotFoundException("Không tìm thấy đơn hàng."));
        List<OrderItemDto> items = order.getItems().stream().map(item -> new OrderItemDto(item.getId(), item.getMenuItem().getId(),
                item.getItemName(), item.getUnitPrice(), item.getQuantity(), item.getLineTotal(), item.getStatus())).toList();
        String date = order.getCreatedAt().atZone(RESTAURANT_ZONE).toLocalDate().toString().replace("-", "");
        return new InvoiceDto("BN-" + date + "-" + String.format(Locale.ROOT, "%06d", order.getId()), order.getId(),
                order.getTrackingCode(), order.getTableNumber(), order.getCustomerName(), items, order.getTotalAmount(),
                order.getStatus(), order.getPaymentMethod(), order.getPaidAt());
    }

    @Transactional
    public InvoiceDto payOrder(Long orderId, PaymentMethod method) {
        if (method == null) throw new IllegalArgumentException("Vui lòng chọn phương thức thanh toán.");
        CustomerOrder order = orderRepository.findDetailedById(orderId)
                .orElseThrow(() -> new EntityNotFoundException("Không tìm thấy đơn hàng."));
        if (order.getStatus() == OrderStatus.COMPLETED) throw new IllegalArgumentException("Đơn hàng đã được thanh toán.");
        if (order.getStatus() != OrderStatus.READY) throw new IllegalArgumentException("Chỉ có thể thanh toán khi tất cả món đã sẵn sàng.");
        order.markPaid(method);
        orderRepository.save(order);
        return getInvoice(orderId);
    }

    @Transactional(readOnly = true)
    public RevenueReportDto getRevenue(LocalDate from, LocalDate to) {
        LocalDate today = LocalDate.now(RESTAURANT_ZONE);
        LocalDate end = to == null ? today : to;
        LocalDate start = from == null ? end.minusDays(29) : from;
        if (start.isAfter(end)) throw new IllegalArgumentException("Ngày bắt đầu không được sau ngày kết thúc.");
        if (start.plusDays(365).isBefore(end)) throw new IllegalArgumentException("Khoảng báo cáo tối đa là 366 ngày.");

        Instant fromInstant = start.atStartOfDay(RESTAURANT_ZONE).toInstant();
        Instant toExclusive = end.plusDays(1).atStartOfDay(RESTAURANT_ZONE).toInstant();
        List<CustomerOrder> paidOrders = orderRepository.findByPaidAtGreaterThanEqualAndPaidAtLessThanOrderByPaidAtDesc(fromInstant, toExclusive);
        Map<LocalDate, List<CustomerOrder>> byDay = paidOrders.stream().collect(Collectors.groupingBy(
                order -> order.getPaidAt().atZone(RESTAURANT_ZONE).toLocalDate()));
        List<DailyRevenueDto> daily = new ArrayList<>();
        for (LocalDate date = start; !date.isAfter(end); date = date.plusDays(1)) {
            List<CustomerOrder> dayOrders = byDay.getOrDefault(date, List.of());
            BigDecimal amount = dayOrders.stream().map(CustomerOrder::getTotalAmount).reduce(BigDecimal.ZERO, BigDecimal::add);
            daily.add(new DailyRevenueDto(date, dayOrders.size(), amount));
        }
        BigDecimal total = paidOrders.stream().map(CustomerOrder::getTotalAmount).reduce(BigDecimal.ZERO, BigDecimal::add);
        BigDecimal average = paidOrders.isEmpty() ? BigDecimal.ZERO : total.divide(BigDecimal.valueOf(paidOrders.size()), 2, java.math.RoundingMode.HALF_UP);
        return new RevenueReportDto(start, end, paidOrders.size(), total, average, daily);
    }

    private MenuItemDto toMenuItemDto(MenuItem item) {
        return new MenuItemDto(item.getId(), item.getName(), item.getDescription(), item.getPrice(), item.getImageUrl(),
                item.getCategory().getId(), item.getCategory().getName(), item.isAvailable());
    }

    private OrderDto toOrderDto(CustomerOrder order) {
        List<OrderItemDto> items = order.getItems().stream().map(item -> new OrderItemDto(item.getId(), item.getMenuItem().getId(),
                item.getItemName(), item.getUnitPrice(), item.getQuantity(), item.getLineTotal(), item.getStatus())).toList();
        return new OrderDto(order.getId(), order.getTrackingCode(), order.getTableNumber(), order.getCustomerName(),
                order.getStatus(), order.getTotalAmount(), order.getCreatedAt(), order.getUpdatedAt(), items,
                order.getPaymentMethod(), order.getPaidAt());
    }

    private MenuItemValues validateMenuItem(MenuItemRequest request) {
        if (request == null) throw new IllegalArgumentException("Thông tin món ăn không hợp lệ.");
        String name = request.name() == null ? "" : request.name().trim();
        if (name.isEmpty() || name.length() > 120) throw new IllegalArgumentException("Tên món cần từ 1 đến 120 ký tự.");
        String description = request.description() == null || request.description().isBlank() ? null : request.description().trim();
        if (description != null && description.length() > 500) throw new IllegalArgumentException("Mô tả tối đa 500 ký tự.");
        if (request.price() == null || request.price().compareTo(BigDecimal.ZERO) <= 0 || request.price().scale() > 2) {
            throw new IllegalArgumentException("Giá món phải lớn hơn 0 và có tối đa 2 chữ số thập phân.");
        }
        String imageUrl = request.imageUrl() == null || request.imageUrl().isBlank() ? null : request.imageUrl().trim();
        if (imageUrl != null && imageUrl.length() > 500) throw new IllegalArgumentException("Đường dẫn ảnh tối đa 500 ký tự.");
        if (request.categoryId() == null) throw new IllegalArgumentException("Vui lòng chọn danh mục.");
        return new MenuItemValues(name, description, request.price(), imageUrl, request.categoryId());
    }

    private record MenuItemValues(String name, String description, BigDecimal price, String imageUrl, Long categoryId) { }

    private String newTrackingCode() {
        String code;
        do {
            StringBuilder value = new StringBuilder(8);
            for (int i = 0; i < 8; i++) value.append(TRACKING_CHARS.charAt(RANDOM.nextInt(TRACKING_CHARS.length())));
            code = value.toString();
        } while (orderRepository.findByTrackingCode(code).isPresent());
        return code;
    }

    private String cleanCustomerName(String name) {
        if (name == null || name.isBlank()) return null;
        String cleaned = name.trim();
        if (cleaned.length() > 100) throw new IllegalArgumentException("Tên khách hàng tối đa 100 ký tự.");
        return cleaned;
    }
}
