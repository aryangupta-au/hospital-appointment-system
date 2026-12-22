package com.aryangupta.hospital;

import com.aryangupta.hospital.config.SeedData;
import com.aryangupta.hospital.repository.*;
import org.springframework.boot.CommandLineRunner;
import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.context.annotation.Bean;

@SpringBootApplication
public class HospitalApplication {
    public static void main(String[] args) {
        SpringApplication.run(HospitalApplication.class, args);
    }

    /** Loads fictional seed data so a fresh local run has something to query. */
    @Bean
    CommandLineRunner seed(DepartmentRepository departments, DoctorRepository doctors,
                           PatientRepository patients) {
        return args -> {
            if (departments.findAll().isEmpty()) SeedData.load(departments, doctors, patients);
        };
    }
}
