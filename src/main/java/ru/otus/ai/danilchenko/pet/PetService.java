package ru.otus.ai.danilchenko.pet;

import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Isolation;
import org.springframework.transaction.annotation.Transactional;
import ru.otus.ai.danilchenko.booking.BookingRepository;
import ru.otus.ai.danilchenko.common.dto.PageResponse;
import ru.otus.ai.danilchenko.common.exception.ConflictException;
import ru.otus.ai.danilchenko.common.exception.NotFoundException;
import ru.otus.ai.danilchenko.pet.dto.PetRequest;
import ru.otus.ai.danilchenko.pet.dto.PetResponse;

@Service
@Transactional
@RequiredArgsConstructor
public class PetService {
    private final PetRepository repository;
    private final PetMapper mapper;
    private final BookingRepository bookings;

    @Transactional(readOnly = true, isolation = Isolation.REPEATABLE_READ)
    public PageResponse<PetResponse> list(int page, int size) {
        var content = repository.findAll(size, (long) page * size).stream().map(mapper::toResponse).toList();
        return new PageResponse<>(content, page, size, repository.count());
    }

    @Transactional(readOnly = true)
    public PetResponse getById(long id) {
        return mapper.toResponse(getEntity(id));
    }

    @Transactional(readOnly = true)
    public Pet getEntity(long id) {
        return repository.findById(id).orElseThrow(() -> notFound(id));
    }

    public PetResponse create(PetRequest request) {
        requireAvailableName(request);
        return mapper.toResponse(repository.save(mapper.toEntity(request, null)));
    }

    public PetResponse update(long id, PetRequest request) {
        Pet current = repository.lockById(id).orElseThrow(() -> notFound(id));
        if (!current.ownerPhone().equals(request.ownerPhone()) || !current.name().equals(request.name())) {
            requireAvailableName(request);
        }
        return mapper.toResponse(repository.save(mapper.toEntity(request, id)));
    }

    public void delete(long id) {
        repository.lockById(id).orElseThrow(() -> notFound(id));
        if (bookings.hasActiveByPet(id)) {
            throw new ConflictException("Pet has active bookings");
        }
        repository.deleteById(id);
    }

    private void requireAvailableName(PetRequest request) {
        if (repository.existsByOwnerPhoneAndName(request.ownerPhone(), request.name())) {
            throw new ConflictException("A pet with this owner phone and name already exists");
        }
    }

    private NotFoundException notFound(long id) {
        return new NotFoundException("Pet %d not found".formatted(id));
    }
}
