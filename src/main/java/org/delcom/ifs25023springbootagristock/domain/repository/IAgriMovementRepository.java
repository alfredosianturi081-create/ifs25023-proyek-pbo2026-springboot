package org.delcom.ifs25023springbootagristock.domain.repository;

import org.delcom.ifs25023springbootagristock.domain.entity.AgriMovement;

import java.util.List;

/** Port penyimpanan riwayat pergerakan stok. */
public interface IAgriMovementRepository extends IRepository<AgriMovement, Integer> {

    List<AgriMovement> findByUserId(int userId);
}
