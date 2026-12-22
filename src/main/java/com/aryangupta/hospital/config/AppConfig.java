package com.aryangupta.hospital.config;

import com.aryangupta.hospital.repository.*;
import com.aryangupta.hospital.service.*;
import java.time.Clock;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

/**
 * Wires the framework-free core into Spring. The default beans use the
 * in-memory repositories so the app runs with no database; point the
 * datasource at PostgreSQL and swap in JDBC repositories for production.
 */
@Configuration
public class AppConfig {
    @Bean Clock clock() { return Clock.systemUTC(); }
    @Bean DepartmentRepository departmentRepository() { return new InMemoryRepositories.Departments(); }
    @Bean DoctorRepository doctorRepository() { return new InMemoryRepositories.Doctors(); }
    @Bean PatientRepository patientRepository() { return new InMemoryRepositories.Patients(); }
    @Bean AppointmentRepository appointmentRepository() { return new InMemoryRepositories.Appointments(); }
    @Bean WaitingListRepository waitingListRepository() { return new InMemoryRepositories.WaitingList(); }

    @Bean DoctorService doctorService(DoctorRepository d, DepartmentRepository dept) {
        return new DoctorService(d, dept);
    }
    @Bean PatientService patientService(PatientRepository p, Clock clock) {
        return new PatientService(p, clock);
    }
    @Bean AppointmentService appointmentService(AppointmentRepository a, DoctorRepository d,
                                                PatientRepository p, WaitingListRepository w, Clock clock) {
        return new AppointmentService(a, d, p, w, clock);
    }
    @Bean WaitingListService waitingListService(WaitingListRepository w, PatientRepository p,
                                                DoctorRepository d, DepartmentRepository dept, Clock clock) {
        return new WaitingListService(w, p, d, dept, clock);
    }
}
