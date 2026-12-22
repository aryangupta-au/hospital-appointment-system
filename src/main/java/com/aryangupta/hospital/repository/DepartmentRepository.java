package com.aryangupta.hospital.repository;

import com.aryangupta.hospital.model.Department;
import java.util.List;
import java.util.Optional;

public interface DepartmentRepository {
    Department save(Department department);
    Optional<Department> findById(long id);
    List<Department> findAll();
}
