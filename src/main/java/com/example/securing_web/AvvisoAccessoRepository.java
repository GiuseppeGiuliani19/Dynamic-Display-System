package com.example.securing_web;

import org.springframework.data.repository.CrudRepository;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;
import java.util.List;

public interface AvvisoAccessoRepository extends CrudRepository<AvvisoAccesso, Long> {

    List<AvvisoAccesso> findTop20ByQuandoAfterOrderByQuandoDesc(LocalDateTime limite);

    @Transactional
    void deleteByQuandoBefore(LocalDateTime limite);
}
