package com.zubova.library.common.application;

import com.zubova.library.common.aop.LogExecutionTime;
import com.zubova.library.common.crud.CrudService;
import com.zubova.library.common.logging.AuditLog;
import com.zubova.library.common.mapping.BaseDtoMapper;
import com.zubova.library.common.persistence.BaseEntity;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.transaction.annotation.Transactional;

@RequiredArgsConstructor
public abstract class AbstractCrudApplicationService<E extends BaseEntity, C, D>
        implements CrudApplicationService<C, D> {

    private final CrudService<E> crudService;
    private final BaseDtoMapper<E, D> dtoMapper;

    @Override
    @LogExecutionTime
    @Transactional(readOnly = true)
    public Page<D> getAll(Pageable pageable) {
        return crudService.getAll(pageable).map(dtoMapper::toDto);
    }

    @Override
    @LogExecutionTime
    @Transactional(readOnly = true)
    public D getById(Long id) {
        return dtoMapper.toDto(crudService.getById(id));
    }

    @Override
    @LogExecutionTime
    @Transactional
    public D create(C request) {
        E entity = createEntity(request);
        E savedEntity = crudService.save(entity);
        AuditLog.afterCommit("CREATE", getClass().getSimpleName(), savedEntity.getId());
        return dtoMapper.toDto(savedEntity);
    }

    @Override
    @LogExecutionTime
    @Transactional
    public D update(Long id, C request) {
        E entity = crudService.getById(id);

        updateEntity(request, entity);
        AuditLog.afterCommit("UPDATE", getClass().getSimpleName(), id);

        return dtoMapper.toDto(entity);
    }

    @Override
    @LogExecutionTime
    @Transactional
    public void delete(Long id) {
        crudService.delete(id);
        AuditLog.afterCommit("DELETE", getClass().getSimpleName(), id);
    }

    protected abstract E createEntity(C request);

    protected abstract void updateEntity(C request, E entity);

}