package org.delcom.ifs25023springbootagristock.adapter.repository;

import org.delcom.ifs25023springbootagristock.domain.entity.AgriInput;
import org.delcom.ifs25023springbootagristock.domain.repository.IAgriInputRepository;

/** Repository katalog in-memory (untuk unit test). */
public class AgriInputRepository extends InMemoryRepository<AgriInput> implements IAgriInputRepository {

    @Override
    protected Integer idOf(AgriInput entity) {
        return entity.getId();
    }

    @Override
    protected void assignId(AgriInput entity, int id) {
        entity.setId(id);
    }
}
