package vn.edu.restaurant.api;

import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;
import vn.edu.restaurant.api.dto.StaffIdentityDto;
import vn.edu.restaurant.domain.StaffRole;

@RestController
@RequestMapping("/api/auth")
public class AuthController {
    @GetMapping("/me")
    public StaffIdentityDto currentUser(Authentication authentication) {
        String role = authentication.getAuthorities().stream().map(a -> a.getAuthority())
                .filter(a -> a.startsWith("ROLE_")).findFirst().orElse("ROLE_EMPLOYEE");
        return new StaffIdentityDto(authentication.getName(), StaffRole.valueOf(role.substring("ROLE_".length())));
    }
}
