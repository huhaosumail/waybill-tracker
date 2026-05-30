package com.ximalaya.waybill.config;

import com.ximalaya.waybill.entity.AdminUser;
import com.ximalaya.waybill.entity.TrackingNode;
import com.ximalaya.waybill.entity.Waybill;
import com.ximalaya.waybill.entity.WaybillStatus;
import com.ximalaya.waybill.repository.AdminUserRepository;
import com.ximalaya.waybill.repository.WaybillRepository;
import org.springframework.boot.CommandLineRunner;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.security.crypto.password.PasswordEncoder;

import java.time.LocalDateTime;

@Configuration
public class DataInitializer {

    @Bean
    CommandLineRunner initData(AdminUserRepository adminRepo,
                               WaybillRepository waybillRepo,
                               PasswordEncoder passwordEncoder) {
        return args -> {
            if (adminRepo.count() == 0) {
                AdminUser admin = new AdminUser();
                admin.setUsername("admin");
                admin.setPassword(passwordEncoder.encode("admin123"));
                adminRepo.save(admin);
            }

            if (waybillRepo.count() == 0) {
                Waybill demo = new Waybill();
                demo.setTrackingNo("WB20250529001");
                demo.setSenderName("张三");
                demo.setSenderPhone("13800001111");
                demo.setReceiverName("李四");
                demo.setReceiverPhone("13900002222");
                demo.setOrigin("上海市浦东新区");
                demo.setDestination("北京市朝阳区");
                demo.setStatus(WaybillStatus.IN_TRANSIT);

                TrackingNode n1 = new TrackingNode();
                n1.setEventTime(LocalDateTime.now().minusDays(2));
                n1.setLocation("上海市浦东新区揽收点");
                n1.setRemark("快件已揽收");
                demo.addNode(n1);

                TrackingNode n2 = new TrackingNode();
                n2.setEventTime(LocalDateTime.now().minusDays(1));
                n2.setLocation("南京转运中心");
                n2.setRemark("到达南京转运中心，正在发往北京");
                demo.addNode(n2);

                TrackingNode n3 = new TrackingNode();
                n3.setEventTime(LocalDateTime.now().minusHours(6));
                n3.setLocation("济南转运中心");
                n3.setRemark("运输中");
                demo.addNode(n3);

                waybillRepo.save(demo);
            }
        };
    }
}
