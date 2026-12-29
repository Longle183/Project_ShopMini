package com.shopmini.auth.config;

import com.shopmini.auth.entity.Address;
import com.shopmini.auth.entity.Role;
import com.shopmini.auth.entity.User;
import com.shopmini.auth.repository.AddressRepository;
import com.shopmini.auth.repository.UserRepository;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.boot.ApplicationArguments;
import org.springframework.boot.ApplicationRunner;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

@Component
public class AuthDataSeeder implements ApplicationRunner {

    private static final Logger log = LoggerFactory.getLogger(AuthDataSeeder.class);

    private final UserRepository userRepository;
    private final AddressRepository addressRepository;
    private final PasswordEncoder passwordEncoder;

    public AuthDataSeeder(
            UserRepository userRepository,
            AddressRepository addressRepository,
            PasswordEncoder passwordEncoder
    ) {
        this.userRepository = userRepository;
        this.addressRepository = addressRepository;
        this.passwordEncoder = passwordEncoder;
    }

    @Override
    @Transactional
    public void run(ApplicationArguments args) {
        seedUserIfAbsent(
                "admin@shopmini.local",
                "Admin@123",
                "Quản trị viên Shop Mini",
                "0900000001",
                Role.ADMIN
        );

        User customer = seedUserIfAbsent(
                "customer@shopmini.local",
                "Customer@123",
                "Nguyễn Văn Khách",
                "0901234567",
                Role.CUSTOMER
        );

        if (!addressRepository.existsByUserId(customer.getId())) {
            Address defaultAddress = new Address();
            defaultAddress.setUserId(customer.getId());
            defaultAddress.setRecipientName("Nguyễn Văn Khách");
            defaultAddress.setPhone("0901234567");
            defaultAddress.setStreet("123 Nguyễn Huệ");
            defaultAddress.setWard("Phường Bến Nghé");
            defaultAddress.setDistrict("Quận 1");
            defaultAddress.setCity("TP. Hồ Chí Minh");
            defaultAddress.setDefault(true);
            addressRepository.save(defaultAddress);
            log.info("Đã khởi tạo địa chỉ giao hàng mặc định cho tài khoản {}", customer.getEmail());
        }
    }

    private User seedUserIfAbsent(String email, String rawPassword, String fullName, String phone, Role role) {
        return userRepository.findByEmail(email).orElseGet(() -> {
            User user = new User();
            user.setEmail(email);
            user.setPasswordHash(passwordEncoder.encode(rawPassword));
            user.setFullName(fullName);
            user.setPhone(phone);
            user.setRole(role);
            user.setActive(true);
            User saved = userRepository.save(user);
            log.info("Đã khởi tạo tài khoản mẫu {} ({})", email, role);
            return saved;
        });
    }
}
