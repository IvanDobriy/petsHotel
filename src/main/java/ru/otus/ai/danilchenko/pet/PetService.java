package ru.otus.ai.danilchenko.pet;

// PetsHotel AI check: рефакторинг PetService, вынос lockById в приватный метод lockPet

import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Isolation;
import org.springframework.transaction.annotation.Transactional;
import ru.otus.ai.danilchenko.booking.BookingRepository;
import ru.otus.ai.danilchenko.common.dto.PageResponse;
import ru.otus.ai.danilchenko.common.exception.ConflictException;
import ru.otus.ai.danilchenko.common.exception.NotFoundException;
import ru.otus.ai.danilchenko.common.exception.ValidationException;
import ru.otus.ai.danilchenko.owner.Owner;
import ru.otus.ai.danilchenko.owner.OwnerRepository;
import ru.otus.ai.danilchenko.pet.dto.PetRequest;
import ru.otus.ai.danilchenko.pet.dto.PetResponse;

@Service
@Transactional
@RequiredArgsConstructor
public class PetService {
    private final PetRepository repository;
    private final PetMapper mapper;
    private final BookingRepository bookings;
    private final OwnerRepository owners;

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
        if (request.ownerId() == null) {
            throw new ValidationException("ownerId", "is required for new pets");
        }
        var owner = requireOwner(request.ownerId());
        var linked = withOwner(request, owner);
        requireAvailableName(linked);
        return mapper.toResponse(repository.save(mapper.toEntity(linked, null)));
    }

    public PetResponse update(long id, PetRequest request) {
        Pet current = lockPet(id);
        if (request.ownerId() != null && !request.ownerId().equals(current.ownerId())) {
            throw new ConflictException("Use the owner assignment endpoint to link a legacy pet");
        }
        var edited = current.ownerId() == null ? legacyUpdate(request, current)
                : withOwner(request, requireOwner(current.ownerId()));
        return saveUpdate(id, current, edited);
    }

    public PetResponse assignOwner(long id, long ownerId) {
        Pet current = lockPet(id);
        if (current.ownerId() != null && !current.ownerId().equals(ownerId)) {
            throw new ConflictException("Pet already belongs to another owner");
        }
        if (current.ownerId() != null) {
            return mapper.toResponse(current);
        }
        var owner = requireOwner(ownerId);
        var request = new PetRequest(owner.id(), owner.name(), owner.phone(), current.name(), current.species(),
                current.breed(), current.birthDate(), current.notes());
        return saveUpdate(id, current, request);
    }

    private PetResponse saveUpdate(long id, Pet current, PetRequest request) {
        if (!current.ownerPhone().equals(request.ownerPhone()) || !current.name().equals(request.name())) {
            requireAvailableName(request);
        }
        return mapper.toResponse(repository.save(mapper.toEntity(request, id)));
    }

    private PetRequest legacyUpdate(PetRequest request, Pet current) {
        var name = request.ownerName() == null ? current.ownerName() : request.ownerName();
        var phone = request.ownerPhone() == null ? current.ownerPhone() : request.ownerPhone();
        if (name.isBlank()) {
            throw new ValidationException("ownerName", "must not be blank");
        }
        return new PetRequest(null, name, phone, request.name(), request.species(), request.breed(),
                request.birthDate(), request.notes());
    }

    private PetRequest withOwner(PetRequest request, Owner owner) {
        return new PetRequest(owner.id(), owner.name(), owner.phone(), request.name(), request.species(),
                request.breed(), request.birthDate(), request.notes());
    }

    private Owner requireOwner(long ownerId) {
        return owners.find(ownerId).orElseThrow(() -> new NotFoundException("Owner not found"));
    }

    public void delete(long id) {
        lockPet(id);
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

    private Pet lockPet(long id) {
        return repository.lockById(id).orElseThrow(() -> notFound(id));
    }

    private NotFoundException notFound(long id) {
        return new NotFoundException("Pet %d not found".formatted(id));
    }
}
