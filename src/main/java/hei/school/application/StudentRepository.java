package hei.school.application;

import java.util.List;
import java.util.Optional;

import hei.school.domain.Student;

/** Port: the two student reads Kilasy actually needs. */
public interface StudentRepository {

    List<Student> findAll();

    Optional<Student> findById(long id);
}
