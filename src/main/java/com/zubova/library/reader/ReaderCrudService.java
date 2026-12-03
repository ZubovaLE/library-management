package com.zubova.library.reader;

import com.zubova.library.common.crud.AbstractCrudService;
import com.zubova.library.exception.ResourceNotFoundException;
import org.springframework.stereotype.Service;

@Service
public class ReaderCrudService extends AbstractCrudService<Reader, ReaderRepository> {

    public ReaderCrudService(ReaderRepository repository) {
        super(repository);
    }

    public void validateExistence(Long id) {
        if (!repository.existsById(id)) {
            throw new ResourceNotFoundException(Reader.class.getSimpleName(), id);
        }
    }

    @Override
    protected Class<Reader> getEntityClass() {
        return Reader.class;
    }

}