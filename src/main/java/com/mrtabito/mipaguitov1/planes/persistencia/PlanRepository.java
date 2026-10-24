package com.mrtabito.mipaguitov1.planes.persistencia;

import com.mrtabito.mipaguitov1.planes.dominio.Plan;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;

public interface PlanRepository extends JpaRepository<Plan, Long> {

    List<Plan> findAllByOrderByPrecioAsc();
}
