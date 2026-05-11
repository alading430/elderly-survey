package com.hewang.survey.config;

import com.hewang.survey.model.AdminUser;
import com.hewang.survey.repository.AdminUserRepository;
import org.springframework.boot.CommandLineRunner;
import org.springframework.stereotype.Component;

@Component
public class DataInitializer implements CommandLineRunner {

    private final AdminUserRepository adminUserRepository;

    public DataInitializer(AdminUserRepository adminUserRepository) {
        this.adminUserRepository = adminUserRepository;
    }

    @Override
    public void run(String... args) {
        if (adminUserRepository.count() == 0) {
            AdminUser admin = new AdminUser();
            admin.setUsername("admin");
            admin.setPassword("Abcd1234!");
            admin.setName("超级管理员");
            admin.setRole("super_admin");
            adminUserRepository.save(admin);

            AdminUser viewer = new AdminUser();
            viewer.setUsername("viewer");
            viewer.setPassword("viewer123");
            viewer.setName("只读观察员");
            viewer.setRole("viewer");
            adminUserRepository.save(viewer);

            System.out.println("[DataInit] 已创建默认管理员账号: admin / Abcd1234!");
        }
    }
}
