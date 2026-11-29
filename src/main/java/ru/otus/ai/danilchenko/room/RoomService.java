package ru.otus.ai.danilchenko.room;

import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Isolation;
import org.springframework.transaction.annotation.Transactional;
import ru.otus.ai.danilchenko.common.dto.PageResponse;
import ru.otus.ai.danilchenko.common.exception.NotFoundException;
import ru.otus.ai.danilchenko.room.dto.RoomRequest;
import ru.otus.ai.danilchenko.room.dto.RoomResponse;

@Service
@Transactional
@RequiredArgsConstructor
public class RoomService {
    private final RoomRepository repository;
    private final RoomMapper mapper;

    @Transactional(readOnly = true, isolation = Isolation.REPEATABLE_READ)
    public PageResponse<RoomResponse> list(int page, int size) {
        var content = repository.findAll(size, (long) page * size).stream().map(mapper::toResponse).toList();
        return new PageResponse<>(content, page, size, repository.count());
    }

    @Transactional(readOnly = true, isolation = Isolation.REPEATABLE_READ)
    public PageResponse<RoomResponse> listActive(RoomType type, int page, int size) {
        var content = repository.findActiveByType(type, size, (long) page * size)
                .stream().map(mapper::toResponse).toList();
        return new PageResponse<>(content, page, size, repository.countActive(type));
    }

    @Transactional(readOnly = true)
    public RoomResponse getById(long id) {
        return mapper.toResponse(repository.findById(id).orElseThrow(() -> notFound(id)));
    }

    @Transactional(readOnly = true)
    public Room getEntity(long id) {
        return repository.findActiveById(id).orElseThrow(() -> notFound(id));
    }

    public RoomResponse create(RoomRequest request) {
        return mapper.toResponse(repository.save(mapper.toEntity(request, null, !Boolean.FALSE.equals(request.active()))));
    }

    public RoomResponse update(long id, RoomRequest request) {
        Room current = repository.lockById(id).orElseThrow(() -> notFound(id));
        boolean active = request.active() == null ? current.active() : request.active();
        return mapper.toResponse(repository.save(mapper.toEntity(request, id, active)));
    }

    public void deactivate(long id) {
        if (!repository.updateActive(id, false)) {
            throw notFound(id);
        }
    }

    private NotFoundException notFound(long id) {
        return new NotFoundException("Room %d not found".formatted(id));
    }
}
