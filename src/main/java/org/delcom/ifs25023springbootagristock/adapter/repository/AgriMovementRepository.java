package org.delcom.ifs25023springbootagristock.adapter.repository;

import org.delcom.ifs25023springbootagristock.domain.entity.AgriMovement;
import org.delcom.ifs25023springbootagristock.domain.repository.IAgriMovementRepository;

import java.util.List;

/** Repository pergerakan stok in-memory (untuk unit test). */
public class AgriMovementRepository extends InMemoryRepository<AgriMovement> implements IAgriMovementRepository {

    @Override
    protected Integer idOf(AgriMovement entity) {
        return entity.getId();
    }

    @Override
    protected void assignId(AgriMovement entity, int id) {
        entity.setId(id);
    }

    @Override
    public List<AgriMovement> findByUserId(int userId) {
        return findBy(m -> m.getUserId() == userId);
    }
}
