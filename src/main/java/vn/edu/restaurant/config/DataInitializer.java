package vn.edu.restaurant.config;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.ApplicationArguments;
import org.springframework.boot.ApplicationRunner;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;
import vn.edu.restaurant.domain.MenuCategory;
import vn.edu.restaurant.domain.MenuItem;
import vn.edu.restaurant.domain.StaffAccount;
import vn.edu.restaurant.domain.StaffRole;
import vn.edu.restaurant.repository.MenuCategoryRepository;
import vn.edu.restaurant.repository.MenuItemRepository;
import vn.edu.restaurant.repository.StaffAccountRepository;
import java.math.BigDecimal;
import java.util.List;

@Component
public class DataInitializer implements ApplicationRunner {
    private final MenuCategoryRepository categoryRepository;
    private final MenuItemRepository itemRepository;
    private final StaffAccountRepository accountRepository;
    private final PasswordEncoder passwordEncoder;
    private final String staffUsername;
    private final String staffPassword;
    private final String kitchenUsername;
    private final String kitchenPassword;
    private final String managerUsername;
    private final String managerPassword;

    public DataInitializer(MenuCategoryRepository categoryRepository, MenuItemRepository itemRepository,
                           StaffAccountRepository accountRepository, PasswordEncoder passwordEncoder,
                           @Value("${app.staff.username}") String staffUsername,
                           @Value("${app.staff.password}") String staffPassword,
                           @Value("${app.kitchen.username}") String kitchenUsername,
                           @Value("${app.kitchen.password}") String kitchenPassword,
                           @Value("${app.manager.username}") String managerUsername,
                           @Value("${app.manager.password}") String managerPassword) {
        this.categoryRepository = categoryRepository;
        this.itemRepository = itemRepository;
        this.accountRepository = accountRepository;
        this.passwordEncoder = passwordEncoder;
        this.staffUsername = staffUsername;
        this.staffPassword = staffPassword;
        this.kitchenUsername = kitchenUsername;
        this.kitchenPassword = kitchenPassword;
        this.managerUsername = managerUsername;
        this.managerPassword = managerPassword;
    }

    @Override
    @Transactional
    public void run(ApplicationArguments args) {
        MenuCategory mains = category("Món chính", "Món Việt quen thuộc, nấu mới sau khi gọi.", 1);
        MenuCategory starters = category("Khai vị", "Món nhẹ để bắt đầu bữa ăn.", 2);
        MenuCategory drinks = category("Đồ uống", "Thức uống mát lành.", 3);

        if (itemRepository.count() == 0) {
            itemRepository.saveAll(List.of(
                    item("Phở bò đặc biệt", "Nước dùng ninh xương 12 giờ, bò tái và nạm.", "89000", mains),
                    item("Cơm tấm sườn nướng", "Sườn nướng mật ong, bì, chả và nước mắm.", "79000", mains),
                    item("Bún chả Hà Nội", "Thịt nướng than hoa, bún tươi và rau thơm.", "75000", mains),
                    item("Gỏi cuốn tôm thịt", "Cuốn tươi với tôm, thịt, rau sống và sốt đậu phộng.", "49000", starters),
                    item("Chả giò giòn", "Chả giò chiên vàng, dùng kèm rau và nước chấm.", "45000", starters),
                    item("Trà đào cam sả", "Trà ô long, đào vàng, cam tươi và sả.", "39000", drinks),
                    item("Cà phê sữa đá", "Cà phê phin đậm vị với sữa đặc.", "32000", drinks)
            ));
        }

        accountRepository.findByUsername(staffUsername).orElseGet(() -> accountRepository.save(
                new StaffAccount(staffUsername, passwordEncoder.encode(staffPassword), StaffRole.EMPLOYEE)));
        accountRepository.findByUsername(kitchenUsername).orElseGet(() -> accountRepository.save(
                new StaffAccount(kitchenUsername, passwordEncoder.encode(kitchenPassword), StaffRole.KITCHEN)));
        accountRepository.findByUsername(managerUsername).orElseGet(() -> accountRepository.save(
                new StaffAccount(managerUsername, passwordEncoder.encode(managerPassword), StaffRole.MANAGER)));
    }

    private MenuCategory category(String name, String description, int sortOrder) {
        return categoryRepository.findByName(name).orElseGet(() -> categoryRepository.save(new MenuCategory(name, description, sortOrder)));
    }

    private MenuItem item(String name, String description, String price, MenuCategory category) {
        return new MenuItem(name, description, new BigDecimal(price), null, category);
    }
}
