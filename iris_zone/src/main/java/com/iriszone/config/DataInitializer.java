package com.iriszone.config;

import com.iriszone.entity.Admin;
import com.iriszone.entity.Ward;
import com.iriszone.repository.AdminRepository;
import com.iriszone.repository.WardRepository;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.CommandLineRunner;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Component;

import java.util.List;

@Component
public class DataInitializer implements CommandLineRunner {
    private static final Logger log = LoggerFactory.getLogger(DataInitializer.class);
    private static final String DEFAULT_PASSWORD = "Admin@123";

    private final AdminRepository a;
    private final WardRepository w;
    private final PasswordEncoder e;

    @Value("${app.admin.email}")
    String email;
    @Value("${app.admin.password}")
    String password;
    @Value("${app.admin.recovery-code}")
    String recoveryCode;

    public DataInitializer(AdminRepository a, WardRepository w, PasswordEncoder e) {
        this.a = a;
        this.w = w;
        this.e = e;
    }

    public void run(String... x) {
        if (a.findByEmailIgnoreCase(email).isEmpty()) {
            Admin n = new Admin();
            n.setEmail(email);
            n.setPassword(e.encode(password));
            a.save(n);
        }
        if (w.count() == 0) {
            w.saveAll(List.of(
                    ward("1", "Ward 1", 28.6139, 77.2090),
                    ward("2", "Ward 2", 28.6200, 77.2200),
                    ward("3", "Ward 3", 28.6050, 77.2000)));
        }
        if (DEFAULT_PASSWORD.equals(password)) {
            log.warn("=======================================================================");
            log.warn(" SECURITY WARNING: the admin account is using the built-in default");
            log.warn(" password because ADMIN_PASSWORD was not set. Set the ADMIN_PASSWORD");
            log.warn(" (and ideally ADMIN_EMAIL) environment variable before deploying this");
            log.warn(" application anywhere other than local development.");
            log.warn("=======================================================================");
        }
        if (recoveryCode == null || recoveryCode.isBlank()) {
            log.info("Admin password recovery is disabled (ADMIN_RECOVERY_CODE is not set). " +
                    "This is the safe default; set it if you want /admin/forgot-password to work.");
        }
    }

    private Ward ward(String n, String name, double lat, double lon) {
        Ward x = new Ward();
        x.setWardNumber(n);
        x.setWardName(name);
        x.setLatitude(lat);
        x.setLongitude(lon);
        return x;
    }
}
