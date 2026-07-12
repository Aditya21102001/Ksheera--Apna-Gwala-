package com.ksheera.bootstrap;

import com.ksheera.catalog.Product;
import com.ksheera.catalog.ProductCategory;
import com.ksheera.catalog.ProductRepository;
import com.ksheera.promotion.PromoCode;
import com.ksheera.promotion.PromoCodeRepository;
import com.ksheera.user.Role;
import com.ksheera.user.User;
import com.ksheera.user.UserRepository;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.boot.CommandLineRunner;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Component;

import java.math.BigDecimal;
import java.util.List;

/** Seeds demo users, a product catalog, and a welcome promo on first run. */
@Component
public class DataSeeder implements CommandLineRunner {

    private static final Logger log = LoggerFactory.getLogger(DataSeeder.class);

    private final UserRepository users;
    private final ProductRepository products;
    private final PromoCodeRepository promos;
    private final PasswordEncoder encoder;

    public DataSeeder(UserRepository users, ProductRepository products,
                      PromoCodeRepository promos, PasswordEncoder encoder) {
        this.users = users;
        this.products = products;
        this.promos = promos;
        this.encoder = encoder;
    }

    @Override
    public void run(String... args) {
        seedUsers();
        seedProducts();
        seedPromos();
    }

    private void seedUsers() {
        if (users.count() > 0) return;
        users.save(user("admin@ksheera.local", "9000000001", "Farm Admin", Role.ADMIN));
        users.save(user("agent@ksheera.local", "9000000002", "Delivery Agent", Role.DELIVERY_AGENT));
        users.save(user("customer@ksheera.local", "9000000003", "Demo Customer", Role.CUSTOMER));
        log.info("Seeded demo users (password: 'password12345').");
    }

    private User user(String email, String phone, String name, Role role) {
        User u = new User();
        u.setEmail(email);
        u.setPhone(phone);
        u.setFullName(name);
        u.setRole(role);
        u.setPasswordHash(encoder.encode("password12345"));
        return u;
    }

    private void seedProducts() {
        if (products.count() > 0) return;
        products.saveAll(List.of(
                product("Fresh Cow Milk", "Farm-fresh full-cream cow milk, delivered daily.",
                        ProductCategory.MILK, "55.00", "1 L", true, true),
                product("Buffalo Milk", "Rich, creamy buffalo milk high in fat.",
                        ProductCategory.MILK, "70.00", "1 L", true, true),
                product("Fresh Curd", "Thick, set curd made from farm milk.",
                        ProductCategory.CURD, "60.00", "500 g", true, false),
                product("Paneer", "Soft, fresh cottage cheese made daily.",
                        ProductCategory.PANEER, "120.00", "250 g", false, true),
                product("Pure Ghee", "Traditional bilona A2 cow ghee.",
                        ProductCategory.GHEE, "650.00", "500 ml", false, true),
                product("White Butter", "Unsalted farm-made white butter.",
                        ProductCategory.BUTTER, "180.00", "250 g", false, false),
                product("Buttermilk", "Spiced, refreshing chaas.",
                        ProductCategory.BUTTERMILK, "25.00", "300 ml", true, false)
        ));
        log.info("Seeded {} products.", products.count());
    }

    private Product product(String name, String desc, ProductCategory cat, String price,
                            String unit, boolean subscribable, boolean featured) {
        Product p = new Product();
        p.setName(name);
        p.setDescription(desc);
        p.setCategory(cat);
        p.setPrice(new BigDecimal(price));
        p.setUnitLabel(unit);
        p.setSubscribable(subscribable);
        p.setFeatured(featured);
        p.setStockQuantity(100);
        return p;
    }

    private void seedPromos() {
        if (promos.count() > 0) return;
        PromoCode welcome = new PromoCode();
        welcome.setCode("WELCOME10");
        welcome.setDescription("10% off your first order (min ₹200)");
        welcome.setType(PromoCode.Type.PERCENT);
        welcome.setValue(new BigDecimal("10"));
        welcome.setMinOrderAmount(new BigDecimal("200"));
        welcome.setMaxDiscount(new BigDecimal("100"));
        promos.save(welcome);
        log.info("Seeded promo WELCOME10.");
    }
}
