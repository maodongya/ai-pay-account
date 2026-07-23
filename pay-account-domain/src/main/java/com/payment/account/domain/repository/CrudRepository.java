package com.payment.account.domain.repository;

import java.util.List;
import java.util.Optional;

public interface CrudRepository<T> {
    T save(T entity);
    boolean update(T entity);
    Optional<T> findById(Long id);
    List<T> findAll();
    boolean deleteById(Long id);
}
